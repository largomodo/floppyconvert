package com.largomodo.floppyconvert;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.largomodo.floppyconvert.core.BatchRunner;
import com.largomodo.floppyconvert.format.CopierFormat;
import com.largomodo.floppyconvert.snes.generators.SyntheticRomFactory;
import com.largomodo.floppyconvert.snes.generators.SyntheticRomFactory.DspChipset;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for recursive directory traversal feature.
 * Verifies that batch mode correctly processes ROMs in nested directory structures
 * and mirrors the source structure in output.
 */
class FloppyConvertRecursionTest {

    @TempDir
    static Path sharedTempDir;

    private static byte[] syntheticRomData;

    @BeforeAll
    static void setUpClass() throws Exception {
        Path syntheticRom = SyntheticRomFactory.generateLoRom(4, 0, DspChipset.ABSENT, "RECURS4L", sharedTempDir);
        syntheticRomData = Files.readAllBytes(syntheticRom);
    }

    @Test
    void testDeepNesting(@TempDir Path tempDir) throws Exception {

        Path inputRoot = tempDir.resolve("input");
        Path outputRoot = tempDir.resolve("output");

        Path categoryDir = inputRoot.resolve("Category");
        Path subCategoryDir = categoryDir.resolve("SubCategory");
        Files.createDirectories(subCategoryDir);

        Path testRom = subCategoryDir.resolve("game.sfc");
        Files.write(testRom, syntheticRomData);

        int exitCode = new CommandLine(new FloppyConvert())
                .setCaseInsensitiveEnumValuesAllowed(true)
                .execute(
                        inputRoot.toString(),
                        "--output-dir", outputRoot.toString(),
                        "--format", "fig"
                );
        assertEquals(0, exitCode, "Conversion should succeed");

        Path expectedCategoryDir = outputRoot.resolve("Category");
        Path expectedSubCategoryDir = expectedCategoryDir.resolve("SubCategory");
        Path expectedGameDir = expectedSubCategoryDir.resolve("game");
        Path expectedImg = expectedGameDir.resolve("game.img");

        assertTrue(Files.exists(expectedCategoryDir), "Category directory should exist");
        assertTrue(Files.isDirectory(expectedCategoryDir), "Category should be directory");
        assertTrue(Files.exists(expectedSubCategoryDir), "SubCategory directory should exist");
        assertTrue(Files.isDirectory(expectedSubCategoryDir), "SubCategory should be directory");
        assertTrue(Files.exists(expectedGameDir), "game directory should exist");
        assertTrue(Files.isDirectory(expectedGameDir), "game should be directory");
        assertTrue(Files.exists(expectedImg), "game.img should exist");
        assertTrue(Files.size(expectedImg) > 0, "game.img should not be empty");
    }

    @Test
    void testSiblingDirectories(@TempDir Path tempDir) throws Exception {

        Path inputRoot = tempDir.resolve("input");
        Path outputRoot = tempDir.resolve("output");

        Path dirA = inputRoot.resolve("A");
        Path dirB = inputRoot.resolve("B");
        Files.createDirectories(dirA);
        Files.createDirectories(dirB);

        Path testRom1 = dirA.resolve("game1.sfc");
        Path testRom2 = dirB.resolve("game2.sfc");
        Files.write(testRom1, syntheticRomData);
        Files.write(testRom2, syntheticRomData);

        int exitCode = new CommandLine(new FloppyConvert())
                .setCaseInsensitiveEnumValuesAllowed(true)
                .execute(
                        inputRoot.toString(),
                        "--output-dir", outputRoot.toString(),
                        "--format", "fig"
                );
        assertEquals(0, exitCode, "Conversion should succeed");

        Path outputA = outputRoot.resolve("A");
        Path outputB = outputRoot.resolve("B");
        Path game1Dir = outputA.resolve("game1");
        Path game2Dir = outputB.resolve("game2");

        assertTrue(Files.exists(outputA), "Output A directory should exist");
        assertTrue(Files.isDirectory(outputA), "Output A should be directory");
        assertTrue(Files.exists(outputB), "Output B directory should exist");
        assertTrue(Files.isDirectory(outputB), "Output B should be directory");
        assertTrue(Files.exists(game1Dir), "game1 directory should exist in A");
        assertTrue(Files.exists(game2Dir), "game2 directory should exist in B");

        assertNotEquals(game1Dir, game2Dir, "game1 and game2 should be in separate directories");

        Path img1 = game1Dir.resolve("game1.img");
        Path img2 = game2Dir.resolve("game2.img");
        assertTrue(Files.exists(img1), "game1.img should exist");
        assertTrue(Files.exists(img2), "game2.img should exist");
    }

    @Test
    void testRootLevelFile(@TempDir Path tempDir) throws Exception {

        Path inputRoot = tempDir.resolve("input");
        Path outputRoot = tempDir.resolve("output");
        Files.createDirectories(inputRoot);

        Path testRom = inputRoot.resolve("game.sfc");
        Files.write(testRom, syntheticRomData);

        int exitCode = new CommandLine(new FloppyConvert())
                .setCaseInsensitiveEnumValuesAllowed(true)
                .execute(
                        inputRoot.toString(),
                        "--output-dir", outputRoot.toString(),
                        "--format", "fig"
                );
        assertEquals(0, exitCode, "Conversion should succeed");

        Path expectedGameDir = outputRoot.resolve("game");
        Path expectedImg = expectedGameDir.resolve("game.img");

        assertTrue(Files.exists(expectedGameDir), "game directory should exist at root of output");
        assertTrue(Files.isDirectory(expectedGameDir), "game should be directory");
        assertTrue(Files.exists(expectedImg), "game.img should exist");
        assertTrue(Files.size(expectedImg) > 0, "game.img should not be empty");

        try (var stream = Files.list(outputRoot)) {
            long directChildCount = stream.filter(Files::isDirectory).count();
            assertEquals(1, directChildCount, "Output root should have exactly one direct child directory");
        }
    }

    @Test
    // The token sits between path and message so failures.log can be filtered with a plain grep.
    void testBatchFailureLineCarriesCategoryToken(@TempDir Path tempDir) throws Exception {
        Path inputRoot = tempDir.resolve("input");
        // Below the root, so the line must carry the path relative to it and not just the file name
        Path subDir = Files.createDirectories(inputRoot.resolve("sub"));
        // 33 Mbit LoROM: ucon64 refuses it, so GD3 fails with SIZE
        Path tooBig = SyntheticRomFactory.generateLoRom(33, 0, DspChipset.ABSENT, "TOOBIG33L", subDir);

        ch.qos.logback.classic.Logger batchLogger =
                (ch.qos.logback.classic.Logger) LoggerFactory.getLogger(BatchRunner.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        batchLogger.addAppender(appender);
        int exitCode;
        try {
            exitCode = new CommandLine(new FloppyConvert())
                    .setCaseInsensitiveEnumValuesAllowed(true)
                    .execute(inputRoot.toString(), "--output-dir", tempDir.resolve("output").toString(), "--format", "gd3");
        } finally {
            batchLogger.detachAppender(appender);
        }

        assertEquals(1, exitCode, "A failed ROM makes the batch exit with 1");
        assertEquals(
                java.util.List.of("FAILED: " + Path.of("sub", tooBig.getFileName().toString())
                        + " - SIZE - LoROM > 32 Mbit -- cannot convert"),
                appender.list.stream().map(ILoggingEvent::getFormattedMessage)
                        .filter(message -> message.startsWith("FAILED")).toList());
    }

    @Test
    // A directory that cannot be read is skipped and reported; the ROMs around it are converted. It may hide ROMs
    // that were never tried, so the batch must not report success.
    void batchSkipsAnUnreadableDirectoryConvertsTheRestAndExitsNonZero(@TempDir Path tempDir) throws Exception {
        Path inputRoot = Files.createDirectories(tempDir.resolve("input"));
        Path outputRoot = tempDir.resolve("output");
        romNamed("root.sfc", inputRoot);
        romNamed("first.sfc", Files.createDirectories(inputRoot.resolve("a_first")));
        Path locked = Files.createDirectories(inputRoot.resolve("m_locked"));
        romNamed("hidden.sfc", locked);
        romNamed("last.sfc", Files.createDirectories(inputRoot.resolve("z_last")));
        Assumptions.assumeTrue(locked.toFile().setReadable(false) && !Files.isReadable(locked),
                "needs a file system that can deny read access (not Windows, not root)");

        List<String> messages;
        int exitCode;
        try {
            ListAppender<ILoggingEvent> appender = attachToBatchLogger();
            try {
                exitCode = new CommandLine(new FloppyConvert())
                        .setCaseInsensitiveEnumValuesAllowed(true)
                        .execute(inputRoot.toString(), "--output-dir", outputRoot.toString(), "--format", "swc");
            } finally {
                detachFromBatchLogger(appender);
            }
            messages = appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
            // ERROR is what takes the line to failures.log
            assertEquals(List.of(ch.qos.logback.classic.Level.ERROR), appender.list.stream()
                    .filter(event -> event.getFormattedMessage().startsWith("SKIPPED")).map(ILoggingEvent::getLevel).toList());
        } finally {
            locked.toFile().setReadable(true);
        }

        assertEquals(1, exitCode);
        try (Stream<Path> files = Files.walk(outputRoot)) {
            assertEquals(
                    List.of(Path.of("a_first", "first", "first.img"), Path.of("root", "root.img"),
                            Path.of("z_last", "last", "last.img")),
                    files.filter(Files::isRegularFile).map(outputRoot::relativize).sorted().toList());
        }
        assertEquals(List.of("SKIPPED: m_locked - cannot read - access denied"),
                messages.stream().filter(message -> message.startsWith("SKIPPED")).toList());
        assertEquals(List.of("Batch incomplete: 3 successful, 0 failed, 1 skipped (could not be read)"),
                messages.stream().filter(message -> message.startsWith("Batch")).toList());
    }

    @Test
    // What cannot be read is known before the first conversion starts, so it is reported first.
    void skippedDirectoriesAreReportedBeforeAnyConversion(@TempDir Path tempDir) throws Exception {
        Path inputRoot = Files.createDirectories(tempDir.resolve("input"));
        romNamed("a.sfc", inputRoot);
        Path locked = Files.createDirectories(inputRoot.resolve("z_locked"));
        Assumptions.assumeTrue(locked.toFile().setReadable(false) && !Files.isReadable(locked),
                "needs a file system that can deny read access (not Windows, not root)");

        ch.qos.logback.classic.Logger root =
                (ch.qos.logback.classic.Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        root.addAppender(appender);
        try {
            new CommandLine(new FloppyConvert()).setCaseInsensitiveEnumValuesAllowed(true)
                    .execute(inputRoot.toString(), "--output-dir", tempDir.resolve("output").toString(), "--format", "swc");
        } finally {
            root.detachAppender(appender);
            locked.toFile().setReadable(true);
        }

        List<String> messages = appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
        int skipped = messages.indexOf("SKIPPED: z_locked - cannot read - access denied");
        int firstConversion = messages.indexOf("Processing: a.sfc");
        assertTrue(skipped >= 0 && firstConversion > skipped, "the skip must be logged before the conversion: " + messages);
    }

    @Test
    // A directory that can be listed but not entered fails once per entry; it is one skip, not one per file.
    void directoryThatCanBeListedButNotEnteredIsReportedOnce(@TempDir Path tempDir) throws Exception {
        Path inputRoot = Files.createDirectories(tempDir.resolve("input"));
        romNamed("a.sfc", inputRoot);
        Path closed = Files.createDirectories(inputRoot.resolve("closed"));
        romNamed("one.sfc", closed);
        romNamed("two.sfc", closed);
        Files.writeString(closed.resolve("readme.txt"), "x");
        Assumptions.assumeTrue(closed.toFile().setExecutable(false) && !Files.isExecutable(closed),
                "needs a file system that can deny search access (not Windows, not root)");

        ListAppender<ILoggingEvent> appender = attachToBatchLogger();
        int exitCode;
        try {
            exitCode = new CommandLine(new FloppyConvert()).setCaseInsensitiveEnumValuesAllowed(true)
                    .execute(inputRoot.toString(), "--output-dir", tempDir.resolve("output").toString(), "--format", "swc");
        } finally {
            detachFromBatchLogger(appender);
            closed.toFile().setExecutable(true);
        }

        assertEquals(1, exitCode);
        assertEquals(
                List.of("SKIPPED: closed - cannot read - access denied",
                        "Batch incomplete: 1 successful, 0 failed, 1 skipped (could not be read)"),
                appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList());
    }

    @Test
    // The walk does not follow links below the root, but the root itself may be one.
    void inputRootMayBeASymbolicLink(@TempDir Path tempDir) throws Exception {
        Path real = Files.createDirectories(tempDir.resolve("real"));
        romNamed("a.sfc", real);
        Path link = tempDir.resolve("link");
        try {
            Files.createSymbolicLink(link, real);
        } catch (IOException | UnsupportedOperationException e) {
            Assumptions.abort("symbolic links are not available here");
        }
        Path outputRoot = tempDir.resolve("output");

        int exitCode = new CommandLine(new FloppyConvert()).setCaseInsensitiveEnumValuesAllowed(true)
                .execute(link.toString(), "--output-dir", outputRoot.toString(), "--format", "swc");

        assertEquals(0, exitCode);
        assertTrue(Files.isRegularFile(outputRoot.resolve(Path.of("a", "a.img"))));
    }

    @Test
    // A link to a ROM file is a ROM: only links to directories are left alone.
    void symbolicLinkToARomFileIsConverted(@TempDir Path tempDir) throws Exception {
        Path elsewhere = Files.createDirectories(tempDir.resolve("elsewhere"));
        romNamed("real.sfc", elsewhere);
        Path inputRoot = Files.createDirectories(tempDir.resolve("input"));
        try {
            Files.createSymbolicLink(inputRoot.resolve("link.sfc"), elsewhere.resolve("real.sfc"));
        } catch (IOException | UnsupportedOperationException e) {
            Assumptions.abort("symbolic links are not available here");
        }
        Path outputRoot = tempDir.resolve("output");

        int exitCode = new CommandLine(new FloppyConvert()).setCaseInsensitiveEnumValuesAllowed(true)
                .execute(inputRoot.toString(), "--output-dir", outputRoot.toString(), "--format", "swc");

        assertEquals(0, exitCode);
        assertTrue(Files.isRegularFile(outputRoot.resolve(Path.of("link", "link.img"))));
    }

    @Test
    // With the input directory itself unreadable there is nothing to skip to: the batch stops and says why.
    void unreadableInputRootStopsTheBatch(@TempDir Path tempDir) throws Exception {
        Path inputRoot = Files.createDirectories(tempDir.resolve("input"));
        romNamed("a.sfc", inputRoot);
        Assumptions.assumeTrue(inputRoot.toFile().setReadable(false) && !Files.isReadable(inputRoot),
                "needs a file system that can deny read access (not Windows, not root)");

        ListAppender<ILoggingEvent> appender = attachToBatchLogger();
        BatchRunner.Result result;
        try {
            result = new BatchRunner(org.mockito.Mockito.mock(com.largomodo.floppyconvert.core.RomProcessor.class))
                    .run(inputRoot, tempDir.resolve("output"), CopierFormat.SWC);
        } finally {
            detachFromBatchLogger(appender);
            inputRoot.toFile().setReadable(true);
        }

        assertEquals(new BatchRunner.Result(0, 0, false), result);
        assertEquals(
                List.of("ERROR: Cannot traverse input directory: access denied",
                        "Batch incomplete: input directory could not be read"),
                appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList());
    }

    @Test
    // A root that cannot be resolved must not pass as an empty, complete batch.
    void danglingLinkAsInputRootStopsTheBatch(@TempDir Path tempDir) throws Exception {
        Path link = tempDir.resolve("link");
        try {
            Files.createSymbolicLink(link, tempDir.resolve("gone"));
        } catch (IOException | UnsupportedOperationException e) {
            Assumptions.abort("symbolic links are not available here");
        }

        ListAppender<ILoggingEvent> appender = attachToBatchLogger();
        BatchRunner.Result result;
        try {
            result = new BatchRunner(org.mockito.Mockito.mock(com.largomodo.floppyconvert.core.RomProcessor.class))
                    .run(link, tempDir.resolve("output"), CopierFormat.SWC);
        } finally {
            detachFromBatchLogger(appender);
        }

        assertEquals(new BatchRunner.Result(0, 0, false), result);
        assertEquals(
                List.of("ERROR: Cannot traverse input directory: does not exist",
                        "Batch incomplete: input directory could not be read"),
                appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList());
    }

    @Test
    // A file system failure on the output side names the path at fault: the ROM in the line is readable.
    void failureOnTheOutputSideNamesTheOutputPath(@TempDir Path tempDir) throws Exception {
        Path inputRoot = Files.createDirectories(tempDir.resolve("input"));
        romNamed("x.sfc", Files.createDirectories(inputRoot.resolve("blk")));
        Path outputRoot = Files.createDirectories(tempDir.resolve("output"));
        // A regular file where the output directory of blk/ is needed
        Path inTheWay = Files.writeString(outputRoot.resolve("blk"), "not a directory");

        ListAppender<ILoggingEvent> appender = attachToBatchLogger();
        int exitCode;
        try {
            exitCode = new CommandLine(new FloppyConvert()).setCaseInsensitiveEnumValuesAllowed(true)
                    .execute(inputRoot.toString(), "--output-dir", outputRoot.toString(), "--format", "swc");
        } finally {
            detachFromBatchLogger(appender);
        }

        assertEquals(1, exitCode);
        assertEquals(List.of("FAILED: " + Path.of("blk", "x.sfc") + " - OTHER - already exists: " + inTheWay),
                appender.list.stream().map(ILoggingEvent::getFormattedMessage)
                        .filter(message -> message.startsWith("FAILED")).toList());
    }

    @Test
    // For a ROM that cannot be read the path is already in the line; the message is the reason.
    void unreadableRomFailsWithTheReason(@TempDir Path tempDir) throws Exception {
        Path inputRoot = Files.createDirectories(tempDir.resolve("input"));
        romNamed("locked.sfc", inputRoot);
        Path rom = inputRoot.resolve("locked.sfc");
        Assumptions.assumeTrue(rom.toFile().setReadable(false) && !Files.isReadable(rom),
                "needs a file system that can deny read access (not Windows, not root)");

        ListAppender<ILoggingEvent> appender = attachToBatchLogger();
        int exitCode;
        try {
            exitCode = new CommandLine(new FloppyConvert()).setCaseInsensitiveEnumValuesAllowed(true)
                    .execute(inputRoot.toString(), "--output-dir", tempDir.resolve("output").toString(), "--format", "swc");
        } finally {
            detachFromBatchLogger(appender);
            rom.toFile().setReadable(true);
        }

        assertEquals(1, exitCode);
        assertEquals(List.of("FAILED: locked.sfc - OTHER - access denied"),
                appender.list.stream().map(ILoggingEvent::getFormattedMessage)
                        .filter(message -> message.startsWith("FAILED")).toList());
    }

    @Test
    void readableTreeIsACompleteBatch(@TempDir Path tempDir) throws Exception {
        Path inputRoot = Files.createDirectories(tempDir.resolve("input"));
        romNamed("a.sfc", inputRoot);
        romNamed("b.sfc", Files.createDirectories(inputRoot.resolve("sub")));

        ListAppender<ILoggingEvent> appender = attachToBatchLogger();
        int exitCode;
        try {
            exitCode = new CommandLine(new FloppyConvert()).setCaseInsensitiveEnumValuesAllowed(true)
                    .execute(inputRoot.toString(), "--output-dir", tempDir.resolve("output").toString(), "--format", "swc");
        } finally {
            detachFromBatchLogger(appender);
        }

        assertEquals(0, exitCode);
        assertEquals(List.of("Batch complete: 2 successful, 0 failed"),
                appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList());
    }

    private static void romNamed(String name, Path dir) throws IOException {
        Path rom = SyntheticRomFactory.generateLoRom(4, 0, DspChipset.ABSENT, dir);
        Files.move(rom, dir.resolve(name));
    }

    private static ListAppender<ILoggingEvent> attachToBatchLogger() {
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        ((ch.qos.logback.classic.Logger) LoggerFactory.getLogger(BatchRunner.class)).addAppender(appender);
        return appender;
    }

    private static void detachFromBatchLogger(ListAppender<ILoggingEvent> appender) {
        ((ch.qos.logback.classic.Logger) LoggerFactory.getLogger(BatchRunner.class)).detachAppender(appender);
    }

    @Test
    void testSymlinkNotFollowed(@TempDir Path tempDir) throws Exception {

        Path inputRoot = tempDir.resolve("input");
        Path outputRoot = tempDir.resolve("output");
        Files.createDirectories(inputRoot);

        Path realDir = tempDir.resolve("real");
        Files.createDirectories(realDir);
        Path testRom = realDir.resolve("game.sfc");
        Files.write(testRom, syntheticRomData);

        Path symlinkDir = inputRoot.resolve("symlinked");
        try {
            Files.createSymbolicLink(symlinkDir, realDir);
        } catch (UnsupportedOperationException | IOException e) {
            Assumptions.abort("Skipping: filesystem does not support symlinks");
        }

        int exitCode = new CommandLine(new FloppyConvert())
                .setCaseInsensitiveEnumValuesAllowed(true)
                .execute(
                        inputRoot.toString(),
                        "--output-dir", outputRoot.toString(),
                        "--format", "fig"
                );
        assertEquals(0, exitCode, "Conversion should succeed");

        Path symlinkOutputDir = outputRoot.resolve("symlinked");
        assertFalse(Files.exists(symlinkOutputDir), "Symlinked directory should not be traversed");

        try (var stream = Files.list(outputRoot)) {
            long fileCount = stream.count();
            assertEquals(0, fileCount, "Output directory should be empty (symlink not followed)");
        }
    }
}
