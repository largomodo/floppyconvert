package com.largomodo.floppyconvert.service;

import com.largomodo.floppyconvert.format.CopierFormat;
import com.largomodo.floppyconvert.snes.generators.SyntheticRomFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the wiring NativeConversionServiceFactory performs: the splitter it hands out interleaves GD3 data.
 */
class ConversionServiceFactoryTest {

    private static final int GD3_HEADER_SIZE = 512;
    private static final int HALF_BANK = 0x8000;

    private final ConversionServiceFactory factory = new NativeConversionServiceFactory();

    @Test
    // A splitter built without the interleaver would still cut two parts, so the bytes are what prove the wiring:
    // GD3 HiROM puts the upper half of each 64 KB bank first.
    void createRomSplitter_wiresGd3InterleavingIntoTheSplitter(@TempDir Path tempDir) throws IOException {
        Path rom = SyntheticRomFactory.generateHiRom(8, SyntheticRomFactory.SRAM_0KB,
                SyntheticRomFactory.DspChipset.ABSENT, tempDir);
        byte[] source = Files.readAllBytes(rom);
        Path out = Files.createDirectories(tempDir.resolve("out"));

        List<File> parts = factory.createRomSplitter().split(rom.toFile(), out, CopierFormat.GD3);

        assertEquals(2, parts.size(), "An 8 Mbit HiROM splits in two 4 Mbit halves");
        File partA = parts.stream().min(Comparator.comparing(File::getName)).orElseThrow();
        byte[] body = Files.readAllBytes(partA.toPath());
        assertArrayEquals(
                Arrays.copyOfRange(source, HALF_BANK, 2 * HALF_BANK),
                Arrays.copyOfRange(body, GD3_HEADER_SIZE, GD3_HEADER_SIZE + HALF_BANK),
                "Part A must start with the upper half of bank 0");
    }

    // The ROM a format converts does not depend on the container it arrives in: an interleaved copier file
    // (what a Super UFO or Game Doctor dump of a HiROM is) gives the parts the plain ROM gives.
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.EnumSource(value = CopierFormat.class, names = {"FIG", "SWC", "UFO"})
    void interleavedCopierFileConvertsLikeThePlainRom(CopierFormat format, @TempDir Path tempDir) throws IOException {
        Path plain = SyntheticRomFactory.generateHiRom(16, SyntheticRomFactory.SRAM_0KB,
                SyntheticRomFactory.DspChipset.ABSENT, Files.createDirectories(tempDir.resolve("plain")));
        byte[] interleaved = new com.largomodo.floppyconvert.snes.SnesInterleaver()
                .interleaveUfoHiRom(Files.readAllBytes(plain));
        byte[] copierFile = new byte[512 + interleaved.length];
        System.arraycopy(interleaved, 0, copierFile, 512, interleaved.length);
        Path dump = Files.createDirectories(tempDir.resolve("dump")).resolve(plain.getFileName());
        Files.write(dump, copierFile);

        List<File> fromPlain = factory.createRomSplitter()
                .split(plain.toFile(), Files.createDirectories(tempDir.resolve("out-plain")), format);
        List<File> fromDump = factory.createRomSplitter()
                .split(dump.toFile(), Files.createDirectories(tempDir.resolve("out-dump")), format);

        assertEquals(fromPlain.size(), fromDump.size());
        for (int i = 0; i < fromPlain.size(); i++) {
            assertEquals(fromPlain.get(i).getName(), fromDump.get(i).getName());
            assertArrayEquals(Files.readAllBytes(fromPlain.get(i).toPath()), Files.readAllBytes(fromDump.get(i).toPath()),
                    "part " + (i + 1));
        }
    }

    // A Game Doctor set split for floppies is one ROM: given its first part, every format gets the parts it
    // gets from the ROM the set was made from, and GD3 gets the set itself back.
    @org.junit.jupiter.params.ParameterizedTest(name = "{0} {1} Mbit to {2}")
    @org.junit.jupiter.params.provider.CsvSource({
            "HiROM, 16, FIG", "HiROM, 16, SWC", "HiROM, 16, UFO", "HiROM, 16, GD3",
            "LoROM, 20, FIG", "LoROM, 20, SWC", "LoROM, 20, UFO", "LoROM, 20, GD3",
            // below 10 Mbit the parts carry an X before their letter
            "HiROM,  8, FIG", "HiROM,  8, GD3",
    })
    void splitGameDoctorSetConvertsLikeTheRomItWasMadeFrom(String type, int sizeMbit, CopierFormat format,
                                                           @TempDir Path tempDir) throws IOException {
        Path romDir = Files.createDirectories(tempDir.resolve("rom"));
        Path rom = type.equals("HiROM")
                ? SyntheticRomFactory.generateHiRom(sizeMbit, SyntheticRomFactory.SRAM_0KB, SyntheticRomFactory.DspChipset.ABSENT, romDir)
                : SyntheticRomFactory.generateLoRom(sizeMbit, SyntheticRomFactory.SRAM_0KB, SyntheticRomFactory.DspChipset.ABSENT, romDir);
        Path setDir = Files.createDirectories(tempDir.resolve("set"));
        List<File> set = factory.createRomSplitter().split(rom.toFile(), setDir, CopierFormat.GD3);
        assertTrue(set.size() > 1, "the fixture must be a set of several parts");
        File firstPart = set.stream().min(Comparator.comparing(File::getName)).orElseThrow();

        List<File> fromRom = factory.createRomSplitter()
                .split(rom.toFile(), Files.createDirectories(tempDir.resolve("from-rom")), format);
        List<File> fromSet = factory.createRomSplitter()
                .split(firstPart, Files.createDirectories(tempDir.resolve("from-set")), format);

        assertEquals(fromRom.size(), fromSet.size());
        for (int i = 0; i < fromRom.size(); i++) {
            assertArrayEquals(Files.readAllBytes(fromRom.get(i).toPath()), Files.readAllBytes(fromSet.get(i).toPath()),
                    "part " + (i + 1));
        }
        if (format == CopierFormat.GD3) {
            assertEquals(set.stream().map(File::getName).sorted().toList(),
                    fromSet.stream().map(File::getName).sorted().toList(), "the set keeps its part names");
        }
    }
}
