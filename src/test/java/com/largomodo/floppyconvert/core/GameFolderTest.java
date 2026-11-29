package com.largomodo.floppyconvert.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameFolderTest {

    private static final GameFolder.Mover MOVE =
            (image, folder) -> Files.move(image, folder.resolve(image.getFileName()), StandardCopyOption.REPLACE_EXISTING);

    @TempDir
    Path tempDir;

    @Test
    void theFolderHoldsTheNewSetAndNothingOfAnEarlierOne() throws IOException {
        Path folder = folderWith("game_1.img", "game_2.img", "game_3.img", "game_4.img");

        GameFolder.replaceSet(folder, "game", set("a", "game_1.img", "game_2.img"), MOVE);

        assertEquals(List.of("game_1.img=a", "game_2.img=a"), contents(folder));
    }

    @Test
    void aSingleDiskAndASetOfSeveralReplaceEachOther() throws IOException {
        Path folder = folderWith("game_1.img", "game_2.img");

        GameFolder.replaceSet(folder, "game", set("a", "game.img"), MOVE);
        assertEquals(List.of("game.img=a"), contents(folder));

        GameFolder.replaceSet(folder, "game", set("b", "game_1.img", "game_2.img"), MOVE);
        assertEquals(List.of("game_1.img=b", "game_2.img=b"), contents(folder));
    }

    @Test
    // Only the names a conversion of this game writes: base.img and base_<n>.img with n from 1, no leading zeros.
    void onlyImageNamesOfThisGameAreRemoved() throws IOException {
        List<String> kept = List.of("notes.txt", "game_1.img.bak", "game_x.img", "game_.img", "game1.img",
                "game_0.img", "game_01.img", "game_-1.img", "other.img", "other_1.img", "xgame_1.img", "gameX1.img",
                "game_2ximg", "gameximg", "game_2.imgx");
        Path folder = folderWith(kept.toArray(String[]::new));
        Files.createDirectories(folder.resolve("game_7.img"));
        Files.writeString(folder.resolve("game_2.img"), "old");
        Files.writeString(folder.resolve("game_10.img"), "old");
        Files.writeString(folder.resolve("game_100.img"), "old");

        GameFolder.replaceSet(folder, "game", set("a", "game.img"), MOVE);

        List<String> expected = new ArrayList<>(kept.stream().map(name -> name + "=old").toList());
        expected.add("game.img=a");
        expected.add("game_7.img=<dir>");
        assertEquals(expected.stream().sorted().toList(), contents(folder));
    }

    @Test
    // Names are compared as they are written: another case is another file.
    void namesInAnotherCaseAreKept() throws IOException {
        Path folder = folderWith("game_2.img");
        Files.writeString(folder.resolve("GAME_2.IMG"), "old");
        org.junit.jupiter.api.Assumptions.assumeTrue(Files.readString(folder.resolve("game_2.img")).equals("old")
                && contents(folder).size() == 2, "needs a case-sensitive file system");
        Files.writeString(folder.resolve("Game_3.img"), "old");

        GameFolder.replaceSet(folder, "game", set("a", "game.img"), MOVE);

        assertEquals(List.of("GAME_2.IMG=old", "Game_3.img=old", "game.img=a"), contents(folder));
    }

    @Test
    // The base name is taken literally: here its dot must not stand for any character.
    void baseNameIsNotAPattern() throws IOException {
        Path folder = folderWith("a.b_2.img", "aXb_2.img", "a.b_3.img");

        GameFolder.replaceSet(folder, "a.b", set("a", "a.b_1.img", "a.b_2.img"), MOVE);

        assertEquals(List.of("a.b_1.img=a", "a.b_2.img=a", "aXb_2.img=old"), contents(folder));
        // A name that would not compile as a pattern
        GameFolder.replaceSet(folderWith("x"), "a{1}(b", set("b", "a{1}(b.img"), MOVE);
    }

    @Test
    // The images are removed after the new set is in place: a move that fails leaves the earlier ones alone.
    void nothingIsRemovedWhenAMoveFails() throws IOException {
        Path folder = folderWith("game_1.img", "game_2.img", "game_3.img");
        AtomicInteger moves = new AtomicInteger();
        GameFolder.Mover failsOnTheSecond = (image, target) -> {
            if (moves.incrementAndGet() == 2) {
                throw new IOException("disk full");
            }
            MOVE.move(image, target);
        };

        IOException e = assertThrows(IOException.class,
                () -> GameFolder.replaceSet(folder, "game", set("a", "game_1.img", "game_2.img"), failsOnTheSecond));

        assertEquals("disk full", e.getMessage());
        assertEquals(List.of("game_1.img=a", "game_2.img=old", "game_3.img=old"), contents(folder));
    }

    @Test
    @Timeout(60)
    // Two conversions into one folder: the second must not start while the first is between its moves, or the
    // two would remove each other's images and leave a mix.
    void aSecondWriterWaitsUntilTheFirstIsDone() throws Exception {
        Path folder = folderWith();
        List<Path> second = set("second", "game.img");
        AtomicInteger secondMoves = new AtomicInteger();

        TwoWriters writers = new TwoWriters(folder, set("first", "game_1.img", "game_2.img", "game_3.img"),
                () -> GameFolder.replaceSet(folder, "game", second, (image, target) -> {
                    secondMoves.incrementAndGet();
                    MOVE.move(image, target);
                }));
        try {
            writers.startFirstAndWaitUntilItHasMovedOneImage();
            assertTrue(writers.secondBlocksOnTheFolder(), "the second writer must wait for the folder");
            assertEquals(0, secondMoves.get());
            assertEquals(List.of("game_1.img=first"), contents(folder));
        } finally {
            writers.releaseAndJoin();
        }

        assertEquals(List.of("game.img=second"), contents(folder), "the complete set of the writer that came last");
    }

    @Test
    @Timeout(60)
    // Two spellings of one folder (a link in the output tree) are one folder.
    void aLinkToTheFolderSharesItsLock() throws Exception {
        Path folder = folderWith();
        Path link = tempDir.resolve("link");
        try {
            Files.createSymbolicLink(link, folder);
        } catch (IOException | UnsupportedOperationException e) {
            org.junit.jupiter.api.Assumptions.abort("symbolic links are not available here");
        }
        List<Path> second = set("second", "game.img");

        TwoWriters writers = new TwoWriters(folder, set("first", "game_1.img"),
                () -> GameFolder.replaceSet(link, "game", second, MOVE));
        try {
            writers.startFirstAndWaitUntilItHasMovedOneImage();
            assertTrue(writers.secondBlocksOnTheFolder(), "a writer through the link must wait for the folder");
        } finally {
            writers.releaseAndJoin();
        }

        assertEquals(List.of("game.img=second"), contents(folder));
    }

    @Test
    // An image that cannot be removed fails the conversion and is named with the reason; so are all the others.
    void imagesThatCannotBeRemovedAreAllReported() throws IOException {
        Path folder = folderWith("game_2.img", "game_3.img");
        org.junit.jupiter.api.Assumptions.assumeTrue(folder.toFile().setWritable(false) && !Files.isWritable(folder),
                "needs a file system that can deny write access (not Windows, not root)");
        try {
            IOException e = assertThrows(IOException.class,
                    () -> GameFolder.replaceSet(folder, "game", List.of(), MOVE));

            assertEquals("The new images are in place, but images of an earlier conversion cannot be removed from "
                    + folder + ": game_2.img (access denied), game_3.img (access denied)", e.getMessage());
            assertEquals(1, e.getSuppressed().length);
        } finally {
            folder.toFile().setWritable(true);
        }
    }

    /**
     * A first writer that stops inside the folder after its first move until released, and a second writer.
     * Daemon threads and bounded joins, so that a failing test cannot leave the folder lock held.
     */
    private static final class TwoWriters {
        private final CountDownLatch firstHasMovedOne = new CountDownLatch(1);
        private final CountDownLatch release = new CountDownLatch(1);
        private final AtomicReference<Throwable> failure = new AtomicReference<>();
        private final Thread first;
        private final Thread second;

        interface Writer {
            void write() throws IOException;
        }

        TwoWriters(Path folder, List<Path> firstSet, Writer secondWriter) {
            first = daemon(() -> GameFolder.replaceSet(folder, "game", firstSet, (image, target) -> {
                MOVE.move(image, target);
                firstHasMovedOne.countDown();
                try {
                    release.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }));
            second = daemon(secondWriter);
        }

        private Thread daemon(Writer writer) {
            Thread thread = new Thread(() -> {
                try {
                    writer.write();
                } catch (Throwable t) {
                    failure.compareAndSet(null, t);
                }
            });
            thread.setDaemon(true);
            return thread;
        }

        void startFirstAndWaitUntilItHasMovedOneImage() throws InterruptedException {
            first.start();
            assertTrue(firstHasMovedOne.await(10, TimeUnit.SECONDS), "the first writer did not start");
        }

        // BLOCKED is waiting for a monitor: the second writer takes none but the folder's
        boolean secondBlocksOnTheFolder() throws InterruptedException {
            second.start();
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            while (second.getState() != Thread.State.BLOCKED && second.isAlive() && System.nanoTime() < deadline) {
                Thread.sleep(5);
            }
            return second.getState() == Thread.State.BLOCKED;
        }

        void releaseAndJoin() throws InterruptedException {
            release.countDown();
            first.join(10_000);
            second.join(10_000);
            assertFalse(first.isAlive() || second.isAlive(), "a writer did not finish");
            assertNull(failure.get(), "a writer failed");
        }
    }

    // A folder whose files all hold "old"
    private Path folderWith(String... names) throws IOException {
        Path folder = Files.createTempDirectory(tempDir, "game");
        for (String name : names) {
            Files.writeString(folder.resolve(name), "old");
        }
        return folder;
    }

    // Images in a workspace of their own, each holding the given text
    private List<Path> set(String content, String... names) throws IOException {
        Path workspace = Files.createTempDirectory(tempDir, "ws");
        List<Path> images = new ArrayList<>();
        for (String name : names) {
            images.add(Files.writeString(workspace.resolve(name), content));
        }
        return images;
    }

    private static List<String> contents(Path folder) throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.map(file -> {
                try {
                    return file.getFileName() + "=" + (Files.isDirectory(file) ? "<dir>" : Files.readString(file));
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }).sorted().toList();
        }
    }
}
