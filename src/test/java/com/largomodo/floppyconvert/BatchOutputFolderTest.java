package com.largomodo.floppyconvert;

import com.largomodo.floppyconvert.snes.SnesInterleaver;
import com.largomodo.floppyconvert.snes.generators.SyntheticRomFactory;
import com.largomodo.floppyconvert.snes.generators.SyntheticRomFactory.DspChipset;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A game's output folder holds the disks of one conversion: the last one.
 */
class BatchOutputFolderTest {

    @TempDir
    Path tempDir;

    @Test
    // GD3 needs four disks for this ROM, SWC three: the fourth GD3 disk must not stay behind as if it were
    // part of the SWC set.
    void rerunWithFewerDisksLeavesOnlyTheNewSet() throws IOException {
        Path input = inputWith("game.sfc", hiRom(32));
        Path output = tempDir.resolve("output");
        Path fresh = tempDir.resolve("fresh");

        assertEquals(0, batch(input, output, "gd3"));
        assertEquals(Set.of("game_1.img", "game_2.img", "game_3.img", "game_4.img"), imagesIn(output.resolve("game")).keySet());

        assertEquals(0, batch(input, output, "swc"));
        assertEquals(0, batch(input, fresh, "swc"));

        assertEquals(Set.of("game_1.img", "game_2.img", "game_3.img"), imagesIn(fresh.resolve("game")).keySet());
        assertEquals(imagesIn(fresh.resolve("game")), imagesIn(output.resolve("game")));
    }

    @Test
    // A set of several disks is named game_1.img ..., a single disk game.img: neither may survive the other.
    void rerunThatChangesBetweenOneAndSeveralDisksLeavesOnlyTheNewSet() throws IOException {
        Path output = tempDir.resolve("output");

        assertEquals(0, batch(inputWith("game.sfc", loRom(16)), output, "swc"));
        assertEquals(Set.of("game_1.img", "game_2.img"), imagesIn(output.resolve("game")).keySet());

        assertEquals(0, batch(inputWith("game.sfc", loRom(4)), output, "swc"));
        assertEquals(Set.of("game.img"), imagesIn(output.resolve("game")).keySet());

        assertEquals(0, batch(inputWith("game.sfc", loRom(16)), output, "swc"));
        assertEquals(Set.of("game_1.img", "game_2.img"), imagesIn(output.resolve("game")).keySet());
    }

    @Test
    // Only names this conversion could have written are removed: base.img and base_<number>.img.
    void filesThatAreNotImagesOfThisGameAreKept() throws IOException {
        Path input = inputWith("game.sfc", loRom(4));
        Path folder = Files.createDirectories(tempDir.resolve("output").resolve("game"));
        List<String> kept = List.of("notes.txt", "game_1.img.bak", "game_x.img", "game_.img", "game1.img",
                "other.img", "other_1.img", "xgame_1.img", "GAME_1.IMG.txt");
        for (String name : kept) {
            Files.writeString(folder.resolve(name), "mine");
        }
        Files.createDirectories(folder.resolve("game_7.img"));
        Files.writeString(folder.resolve("game_2.img"), "stale");

        assertEquals(0, batch(input, tempDir.resolve("output"), "swc"));

        try (Stream<Path> files = Files.list(folder)) {
            assertEquals(Stream.concat(kept.stream(), Stream.of("game.img", "game_7.img")).sorted().toList(),
                    files.map(file -> file.getFileName().toString()).sorted().toList());
        }
        for (String name : kept) {
            assertEquals("mine", Files.readString(folder.resolve(name)), name);
        }
    }

    @Test
    // The image names carry the sanitized base name, the folder the original one.
    void staleImagesOfAGameWithSpecialCharactersAreRemoved() throws IOException {
        Path input = inputWith("Game & Co. (USA).sfc", loRom(4));
        Path output = tempDir.resolve("output");
        Path folder = Files.createDirectories(output.resolve("Game & Co. (USA)"));
        Files.writeString(folder.resolve("Game___Co.__USA__2.img"), "stale");

        assertEquals(0, batch(input, output, "swc"));

        assertEquals(Set.of("Game___Co.__USA_.img"), imagesIn(folder).keySet());
    }

    @Test
    // Without a folder per game the directory is shared, and game_2.img may be the image of a ROM called game_2.
    void singleFileModeRemovesNothing() throws IOException {
        Path rom = inputWith("game.sfc", loRom(4)).resolve("game.sfc");
        Path output = Files.createDirectories(tempDir.resolve("output"));
        Files.writeString(output.resolve("game_2.img"), "another conversion");

        assertEquals(0, run(rom.toString(), "--output-dir", output.toString(), "--format", "swc"));

        assertEquals(Set.of("game.img", "game_2.img"), imagesIn(output).keySet());
        assertEquals("another conversion", Files.readString(output.resolve("game_2.img")));
    }

    @Test
    // One game in two containers: both conversions write the same set, so nothing is removed and nothing differs.
    void sameGameInTwoContainersGivesTheSetOfEitherAlone() throws IOException {
        byte[] rom = hiRom(16);
        Path both = inputWith("game.sfc", rom);
        Files.write(both.resolve("game.ufo"), interleavedUfoFile(rom));
        Path alone = Files.createDirectories(tempDir.resolve("alone"));
        Files.write(alone.resolve("game.sfc"), rom);

        assertEquals(0, batch(both, tempDir.resolve("out-both"), "fig"));
        assertEquals(0, batch(alone, tempDir.resolve("out-alone"), "fig"));

        Map<String, String> alone16 = imagesIn(tempDir.resolve("out-alone").resolve("game"));
        assertEquals(Set.of("game_1.img", "game_2.img"), alone16.keySet());
        assertEquals(alone16, imagesIn(tempDir.resolve("out-both").resolve("game")));
    }

    @RepeatedTest(3)
    // Two different games under one base name in one batch: the folder holds the complete set of one of them
    // and nothing of the other. (That concurrent writers cannot mix is GameFolderTest's to show.)
    void twoGamesUnderOneBaseNameLeaveOneCompleteSet() throws IOException {
        byte[] small = loRom(4);
        byte[] large = hiRom(32);
        Path input = inputWith("game.sfc", small);
        Files.write(input.resolve("game.fig"), withCopierHeader(large));
        Path output = tempDir.resolve("output");

        assertEquals(0, batch(input, output, "swc"));

        Map<String, String> smallSet = setOf("game.sfc", small);
        Map<String, String> largeSet = setOf("game.sfc", large);
        assertEquals(Set.of("game.img"), smallSet.keySet());
        assertEquals(Set.of("game_1.img", "game_2.img", "game_3.img"), largeSet.keySet());
        Map<String, String> result = imagesIn(output.resolve("game"));
        assertTrue(result.equals(smallSet) || result.equals(largeSet), "a mix of two sets: " + result.keySet());
    }

    private Map<String, String> setOf(String name, byte[] rom) throws IOException {
        Path dir = Files.createTempDirectory(tempDir, "set");
        Path in = Files.createDirectories(dir.resolve("in"));
        Files.write(in.resolve(name), rom);
        assertEquals(0, batch(in, dir.resolve("out"), "swc"));
        return imagesIn(dir.resolve("out").resolve("game"));
    }

    private Path inputWith(String name, byte[] rom) throws IOException {
        Path input = Files.createDirectories(tempDir.resolve("input"));
        Files.write(input.resolve(name), rom);
        return input;
    }

    private byte[] loRom(int sizeMbit) throws IOException {
        return Files.readAllBytes(SyntheticRomFactory.generateLoRom(sizeMbit, 0, DspChipset.ABSENT, Files.createTempDirectory(tempDir, "gen")));
    }

    private byte[] hiRom(int sizeMbit) throws IOException {
        return Files.readAllBytes(SyntheticRomFactory.generateHiRom(sizeMbit, 0, DspChipset.ABSENT, Files.createTempDirectory(tempDir, "gen")));
    }

    private static byte[] withCopierHeader(byte[] rom) {
        byte[] file = new byte[512 + rom.length];
        System.arraycopy(rom, 0, file, 512, rom.length);
        return file;
    }

    private static byte[] interleavedUfoFile(byte[] hiRom) {
        return withCopierHeader(new SnesInterleaver().interleaveUfoHiRom(hiRom));
    }

    private static int batch(Path input, Path output, String format) {
        return run(input.toString(), "--output-dir", output.toString(), "--format", format);
    }

    private static int run(String... args) {
        return new CommandLine(new FloppyConvert()).setCaseInsensitiveEnumValuesAllowed(true).execute(args);
    }

    // File name -> SHA-1 of every *.img in the directory
    private static Map<String, String> imagesIn(Path dir) throws IOException {
        Map<String, String> images = new TreeMap<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.filter(f -> f.getFileName().toString().endsWith(".img") && Files.isRegularFile(f)).toList()) {
                try {
                    byte[] digest = java.security.MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(file));
                    images.put(file.getFileName().toString(), HexFormat.of().formatHex(digest));
                } catch (java.security.NoSuchAlgorithmException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        return images;
    }
}
