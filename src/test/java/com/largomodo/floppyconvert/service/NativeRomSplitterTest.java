// createRom helpers use checksum=0x0001, complement=0xFFFE to satisfy the SnesRom checksum invariant.
package com.largomodo.floppyconvert.service;

import com.largomodo.floppyconvert.format.CopierFormat;
import com.largomodo.floppyconvert.service.split.SplitStrategyFactory;
import com.largomodo.floppyconvert.snes.RomType;
import com.largomodo.floppyconvert.snes.SnesConstants;
import com.largomodo.floppyconvert.snes.SnesInterleaver;
import com.largomodo.floppyconvert.snes.SnesRom;
import com.largomodo.floppyconvert.snes.SnesRomReader;
import com.largomodo.floppyconvert.snes.UnsupportedHardwareException;
import com.largomodo.floppyconvert.snes.header.HeaderGenerator;
import com.largomodo.floppyconvert.snes.header.HeaderGeneratorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Integration tests for NativeRomSplitter with mocked dependencies.
 * <p>
 * Tests verify NativeRomSplitter orchestration: filename construction (FIG/UFO/GD3
 * SF-Code, X-padding, sanitization), padding boundaries, validator wiring, IOException
 * propagation, null-input and non-directory work-dir guards, and extended HiROM
 * acceptance/rejection. (ref: DL-005)
 * <p>
 * Split-mechanics (chunk count, flag sequencing, HiROM threshold dispatch)
 * are covered by StandardSplitStrategyTest, Gd3SplitStrategyTest,
 * UfoHiRomSplitStrategyTest, and SplitStrategyFactoryTest.strategyMatrix. (ref: DL-004)
 */
class NativeRomSplitterTest {

    @TempDir
    Path tempDir;

    private SnesRomReader mockReader;
    private HeaderGeneratorFactory mockHeaderFactory;
    private HeaderGenerator mockHeaderGenerator;
    private NativeRomSplitter splitter;

    @BeforeEach
    void setUp() {
        mockReader = mock(SnesRomReader.class);
        mockHeaderFactory = mock(HeaderGeneratorFactory.class);
        mockHeaderGenerator = mock(HeaderGenerator.class);
        // Real strategies and a real interleaver: GD3 padding, interleave and naming are the behaviour under
        // test; only the reader and the header generators are mocked. (ref: DL-004, DL-007)
        splitter = new NativeRomSplitter(mockReader, mockHeaderFactory, new SplitStrategyFactory(new SnesInterleaver()));
    }

    @Test
    void testSnesRomReaderThrowsIOException() throws IOException {
        File inputRom = createRomFile("test.sfc");

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenThrow(new IOException("Failed to read ROM"));

        IOException exception = assertThrows(IOException.class, () ->
                splitter.split(inputRom, tempDir, CopierFormat.SWC)
        );

        assertEquals("Failed to read ROM", exception.getMessage());
        verify(mockReader, times(1)).load(eq(inputRom.toPath()), any(CopierFormat.class));
        verifyNoInteractions(mockHeaderFactory);
    }

    @Test
    void testFigFileNaming() throws IOException {
        File inputRom = createRomFile("game.sfc");
        byte[] romData = createRomData(1024 * 1024); // 8 Mbit = 2 parts
        SnesRom rom = createLoRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.FIG)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.FIG);

        assertEquals(2, parts.size());
        assertEquals("game.1", parts.getFirst().getName());
        assertEquals("game.2", parts.get(1).getName());
    }

    @Test
    void testUfoFileNaming() throws IOException {
        File inputRom = createRomFile("game.sfc");
        byte[] romData = createRomData(1024 * 1024); // 8 Mbit = 2 parts
        SnesRom rom = createLoRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.UFO)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.UFO);

        assertEquals(2, parts.size());
        assertEquals("game.1gm", parts.getFirst().getName());
        assertEquals("game.2gm", parts.get(1).getName());
    }

    @Test
    void testGd3SingleFileNaming() throws IOException {
        File inputRom = createRomFile("SuperMario.sfc");
        byte[] romData = createRomData(512 * 1024);
        SnesRom rom = createLoRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.GD3)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.GD3);

        assertEquals(1, parts.size());
        assertEquals("SF4SUP.078", parts.getFirst().getName(),
                "A single GD3 part carries neither a part letter nor underscore padding");
    }

    @Test
    void testGd3MultiFileLoRomNaming() throws IOException {
        File inputRom = createRomFile("StreetFighter.sfc");
        byte[] romData = createRomData(2 * 1024 * 1024);
        SnesRom rom = createLoRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.GD3)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.GD3);

        assertEquals(2, parts.size());
        assertEquals("SF16STRA.078", parts.getFirst().getName());
        assertEquals("SF16STRB.078", parts.get(1).getName());
    }

    @Test
    // X-padding triggers when the size digits are below 10 — see testGd3_8MbitHiRom_ForceSplitTo4Mbit
    void testGd3MultiFileHiRomNoXPadding16Mbit() throws IOException {
        File inputRom = createRomFile("ChronoTrigger.sfc");
        byte[] romData = createRomData(2 * 1024 * 1024);
        SnesRom rom = createHiRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.GD3)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.GD3);

        assertEquals(2, parts.size(), "A 16 Mbit HiROM is split in two halves");
        assertEquals("SF16CHRA.078", parts.getFirst().getName());
        assertEquals("SF16CHRB.078", parts.get(1).getName());
    }

    @Test
    void testGd3MultiFileHiRomWithoutXPadding() throws IOException {
        File inputRom = createRomFile("TestGame.sfc");
        byte[] romData = createRomData(3 * 1024 * 1024);
        SnesRom rom = createHiRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.GD3)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.GD3);

        assertEquals(3, parts.size());
        assertEquals("SF24TESA.078", parts.getFirst().getName());
        assertEquals("SF24TESB.078", parts.get(1).getName());
        assertEquals("SF24TESC.078", parts.get(2).getName());
    }

    @Test
    void testGd3NameSanitization() throws IOException {
        // Only letters and digits reach the name, so the name is the same in the split and on the floppy
        File inputRom = createRomFile("My-Game!.sfc");
        byte[] romData = createRomData(512 * 1024);
        SnesRom rom = createHiRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.GD3)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.GD3);

        assertEquals(2, parts.size());
        assertEquals("SF4MYGXA.078", parts.getFirst().getName());
        assertEquals("SF4MYGXB.078", parts.get(1).getName());
    }

    @Test
    // A space is skipped, and the character the name is then short of is an X.
    void testGd3SpacesAreSkippedAndShortNamesPaddedWithX() throws IOException {
        File inputRom = createRomFile("a b.sfc");
        byte[] romData = createRomData(512 * 1024);
        SnesRom rom = createLoRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.GD3)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.GD3);

        assertEquals(1, parts.size());
        assertEquals("SF4ABX.078", parts.getFirst().getName());
    }

    @Test
    void testGd3SourceAlreadyNamedWithSizePrefixKeepsItsName() throws IOException {
        File inputRom = createRomFile("sf16Chr.sfc");
        byte[] romData = createRomData(2 * 1024 * 1024);
        SnesRom rom = createHiRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.GD3)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.GD3);

        assertEquals("SF16CHRA.078", parts.getFirst().getName());
    }

    @Test
    void testGd3HiRom10MbitNameUsesPaddedSize() throws IOException {
        File inputRom = createRomFile("ActRaiser.sfc");
        byte[] romData = createRomData(10 * SnesConstants.MBIT);
        SnesRom rom = createHiRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.GD3)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.GD3);

        assertEquals(2, parts.size(), "10 Mbit pads to 12 Mbit and splits in two 6 Mbit halves");
        assertEquals("SF12ACTA.078", parts.getFirst().getName());
        assertEquals("SF12ACTB.078", parts.get(1).getName());
        // The mocked header generator returns 512 bytes for every part
        assertEquals(6 * SnesConstants.MBIT + 512, parts.getFirst().length());
        assertEquals(6 * SnesConstants.MBIT + 512, parts.get(1).length());
    }

    @Test
    void testGd3NineMbitLoRomKeepsDistinctPartNames() throws IOException {
        // ucon64 writes the part letter past the end of the 6-character name, so both parts get one name and the
        // second overwrites the first. An X before the letter, as for every ROM below 10 Mbit, keeps the set usable. (ref: DL-021)
        File inputRom = createRomFile("test.sfc");
        byte[] romData = createRomData(9 * SnesConstants.MBIT);
        SnesRom rom = createLoRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.GD3)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.GD3);

        assertEquals(2, parts.size());
        assertEquals("SF9TESXA.078", parts.getFirst().getName());
        assertEquals("SF9TESXB.078", parts.get(1).getName());
    }

    @Test
    void testNonExistentInputRom() {
        File nonExistentRom = new File("/nonexistent/path/test.sfc");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                splitter.split(nonExistentRom, tempDir, CopierFormat.SWC)
        );

        assertTrue(exception.getMessage().contains("Input ROM does not exist"));
    }

    @Test
    void testNullInputRom() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                splitter.split(null, tempDir, CopierFormat.SWC)
        );

        assertTrue(exception.getMessage().contains("Input ROM does not exist"));
    }

    @Test
    void testNullWorkDir() throws IOException {
        File inputRom = createRomFile("test.sfc");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                splitter.split(inputRom, null, CopierFormat.SWC)
        );

        assertTrue(exception.getMessage().contains("Work directory is not a directory"));
    }

    @Test
    void testNonDirectoryWorkDir() throws IOException {
        File inputRom = createRomFile("test.sfc");
        Path notADirectory = tempDir.resolve("notADirectory.txt");
        Files.write(notADirectory, new byte[]{0x01});

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                splitter.split(inputRom, notADirectory, CopierFormat.SWC)
        );

        assertTrue(exception.getMessage().contains("Work directory is not a directory"));
    }

    // FIG, SWC and UFO LoROM share one path, ucon64's: the ROM is copied as it is and cut in 4 Mbit parts, the
    // last part holding what is left. Nothing is padded or mirrored, so the parts joined are the ROM.
    @org.junit.jupiter.params.ParameterizedTest(name = "{0} {1} {2} bytes -> parts of {3}")
    @org.junit.jupiter.params.provider.CsvSource({
            "SWC, LoROM, 131072,  131072",                  // 1 Mbit is not padded to 2
            "FIG, LoROM, 393216,  393216",                  // 3 Mbit is not padded to 4
            "SWC, LoROM, 524288,  524288",
            "FIG, LoROM, 1572864, 524288 524288 524288",    // 12 Mbit is three parts, not four
            "SWC, HiROM, 1310720, 524288 524288 262144",    // 10 Mbit HiROM: the mapping makes no difference
            "FIG, HiROM, 2621440, 524288 524288 524288 524288 524288",  // 20 Mbit is five parts, not eight
            "UFO, LoROM, 1310725, 524288 524288 262149",    // an odd tail stays an odd tail
            "FIG, LoROM, 4718592, 524288 524288 524288 524288 524288 524288 524288 524288 524288", // 36 Mbit
    })
    void testPlainPathCopiesTheRomUnpadded(CopierFormat format, String type, int sizeBytes, String expectedSizes)
            throws IOException {
        File inputRom = createRomFile("test.sfc");
        byte[] romData = createRomData(sizeBytes);
        SnesRom rom = type.equals("HiROM") ? createHiRom(romData) : createLoRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(format)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, format);

        java.io.ByteArrayOutputStream joined = new java.io.ByteArrayOutputStream();
        List<String> sizes = new java.util.ArrayList<>();
        for (File part : parts) {
            byte[] bytes = Files.readAllBytes(part.toPath());
            joined.write(bytes, 512, bytes.length - 512);
            sizes.add(String.valueOf(bytes.length - 512));
        }
        assertEquals(expectedSizes, String.join(" ", sizes));
        assertArrayEquals(romData, joined.toByteArray());
    }

    // Only GD3 output splits a Game Doctor input as it is; for any other format it is an ordinary ROM that goes
    // through the format's own path and gets the format's own header.
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.EnumSource(value = CopierFormat.class, names = {"FIG", "SWC", "UFO"})
    void testGameDoctorInputIsNotPassedThroughForOtherFormats(CopierFormat format) throws IOException {
        File inputRom = createRomFile("SF8TEST");
        byte[] romData = createRomData(8 * SnesConstants.MBIT);
        SnesRom rom = new SnesRom(romData, RomType.LoROM, 0, "TEST ROM", false, 0, 0, 0, 0x0001, 0xFFFE,
                0, false, true);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(format)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, format);

        assertEquals(2, parts.size());
        verify(mockHeaderGenerator, times(2)).generateHeader(eq(rom), eq(4 * SnesConstants.MBIT), anyInt(), anyBoolean(), anyByte());
        assertArrayEquals(Arrays.copyOfRange(romData, 0, 4 * SnesConstants.MBIT),
                Arrays.copyOfRange(Files.readAllBytes(parts.getFirst().toPath()), 512, 512 + 4 * SnesConstants.MBIT));
    }

    // More than 9 parts of 4 Mbit is refused for every format on the plain path, before anything is written.
    // The splitter used to cut such a ROM down to 32 Mbit and report success.
    @org.junit.jupiter.params.ParameterizedTest(name = "{0} {1}")
    @org.junit.jupiter.params.provider.CsvSource({
            "FIG, LoROM", "FIG, HiROM", "SWC, LoROM", "SWC, HiROM", "UFO, LoROM",
    })
    void testPlainPathRefusesMoreThanNineParts(CopierFormat format, String type) throws IOException {
        File inputRom = createRomFile("test.sfc");
        byte[] romData = createRomData(36 * SnesConstants.MBIT + 1);
        SnesRom rom = type.equals("HiROM") ? createHiRom(romData) : createLoRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(format)).thenReturn(mockHeaderGenerator);

        UnsupportedHardwareException e = assertThrows(UnsupportedHardwareException.class,
                () -> splitter.split(inputRom, tempDir, format));

        assertEquals("ROM needs 10 parts of 4 Mbit; at most 9 parts (36 Mbit) fit", e.getMessage());
        try (var files = Files.list(tempDir)) {
            assertEquals(List.of(inputRom.toPath()), files.toList(), "nothing may be written for a refused ROM");
        }
    }

    @Test
    void testGd3HiRomPaddingHandledByInterleaver() throws IOException {
        File inputRom = createRomFile("test.sfc");
        byte[] romData = createRomData(384 * 1024); // 3 Mbit - small HiROM
        SnesRom rom = createHiRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.GD3)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.GD3);

        // 3 Mbit stays 3 Mbit (rounded up to 1 Mbit only) and splits in two halves
        assertEquals(2, parts.size());
        assertEquals(192 * 1024 + 512, parts.getFirst().length());
        assertEquals(192 * 1024 + 512, parts.get(1).length());
    }

    @Test
    void testGd3LoRomSmallRomNotPadded() throws IOException {
        File inputRom = createRomFile("test.sfc");
        byte[] romData = createRomData(128 * 1024); // 1 Mbit LoROM
        SnesRom rom = createLoRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.GD3)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.GD3);

        // GD3 LoROM is never padded, interleaved or truncated
        assertEquals(1, parts.size(), "GD3 LoROM 1Mbit should produce single part");
        assertEquals(128 * 1024 + 512, parts.getFirst().length(),
                "GD3 LoROM keeps its 128KB size: data + 512-byte header (only first part gets header)");
    }

    @Test
    // The input header is on part A unchanged and the body is not re-interleaved.
    void testGd3PreHeaderedInputIsSplitAsIs() throws IOException {
        int bodySize = 16 * SnesConstants.MBIT;
        byte[] body = createRomData(bodySize);
        byte[] sourceHeader = new byte[512];
        for (int i = 0; i < sourceHeader.length; i++) {
            sourceHeader[i] = (byte) (0x5A + i);
        }
        Path input = tempDir.resolve("game.sfc");
        byte[] file = new byte[512 + bodySize];
        System.arraycopy(sourceHeader, 0, file, 0, 512);
        System.arraycopy(body, 0, file, 512, bodySize);
        Files.write(input, file);

        // The reader reports the linear body; the splitter must still cut the file's own bytes
        SnesRom rom = new SnesRom(new byte[bodySize], RomType.LoROM, 0, "Test ROM", false, 0, 0, 0, 0x0001, 0xFFFE,
                0, false, true);
        when(mockReader.load(eq(input), any(CopierFormat.class))).thenReturn(rom);

        Path out = Files.createDirectory(tempDir.resolve("out"));

        List<File> parts = splitter.split(input.toFile(), out, CopierFormat.GD3);

        assertEquals(2, parts.size());
        assertEquals("SF16GAMA.078", parts.getFirst().getName());
        byte[] partA = Files.readAllBytes(parts.getFirst().toPath());
        assertArrayEquals(sourceHeader, Arrays.copyOfRange(partA, 0, 512), "Part A starts with the source header");
        assertArrayEquals(Arrays.copyOfRange(body, 0, 8 * SnesConstants.MBIT), Arrays.copyOfRange(partA, 512, partA.length));
        byte[] partB = Files.readAllBytes(parts.get(1).toPath());
        assertArrayEquals(Arrays.copyOfRange(body, 8 * SnesConstants.MBIT, bodySize), partB, "Part B has no header");
        verifyNoInteractions(mockHeaderFactory);
    }

    // A UFO HiROM is rounded up to the next Mbit only (10 to 12 Mbit: 12), interleaved, and cut in 4 Mbit parts
    // plus what is left, unless the size has a part list of its own (ucon64 snes_ufo and snes_split_ufo).
    @org.junit.jupiter.params.ParameterizedTest(name = "{0} bytes -> parts of {1} Mbit")
    @org.junit.jupiter.params.provider.CsvSource({
            "393216,  3",          // 3 Mbit: one part
            "786432,  4 2",        // 6 Mbit
            "1048576, 4 4",        // 8 Mbit is not padded to 12
            "2097152, 4 4 4 4",    // 16 Mbit is not padded to 20
            "1310720, 4 2 4 2",    // 10 Mbit is padded to 12
            "1114112, 4 4 1",      // 64 kB over 8 Mbit is rounded up to 9
    })
    void testUfoHiRomPartSizes(int sizeBytes, String expectedMbit) throws IOException {
        File inputRom = createRomFile("test.sfc");
        SnesRom rom = createHiRom(createRomData(sizeBytes));

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.UFO)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.UFO);

        assertEquals(expectedMbit, parts.stream()
                .map(part -> String.valueOf((part.length() - 512) / SnesConstants.MBIT))
                .collect(java.util.stream.Collectors.joining(" ")));
    }

    @Test
    void testUfoHiRomDataIsInterleaved() throws IOException {
        File inputRom = createRomFile("test.sfc");
        // 8 Mbit whose every 32 kB block holds its own number
        byte[] romData = new byte[8 * SnesConstants.MBIT];
        for (int i = 0; i < romData.length; i++) {
            romData[i] = (byte) (i / 0x8000);
        }
        SnesRom rom = createHiRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.UFO)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.UFO);

        // The first part holds the upper 32 kB of every 64 kB block (odd numbers), the second the lower (even)
        byte[] first = Files.readAllBytes(parts.getFirst().toPath());
        byte[] second = Files.readAllBytes(parts.get(1).toPath());
        for (int block = 0; block < 16; block++) {
            assertEquals(2 * block + 1, first[512 + block * 0x8000], "first part, block " + block);
            assertEquals(2 * block, second[512 + block * 0x8000], "second part, block " + block);
        }
    }

    @Test
    void testUfoLoRomIsNotPadded() throws IOException {
        File inputRom = createRomFile("test.sfc");
        // 10 Mbit and 5 bytes: ucon64 copies a LoROM as it is, so the last part is what is left
        byte[] romData = createRomData(10 * SnesConstants.MBIT + 5);
        SnesRom rom = createLoRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.UFO)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.UFO);

        assertEquals(3, parts.size());
        byte[] joined = new byte[romData.length];
        int offset = 0;
        for (File part : parts) {
            byte[] bytes = Files.readAllBytes(part.toPath());
            System.arraycopy(bytes, 512, joined, offset, bytes.length - 512);
            offset += bytes.length - 512;
        }
        assertEquals(romData.length, offset);
        assertArrayEquals(romData, joined);
        verify(mockHeaderGenerator).generateHeader(eq(rom), eq(2 * SnesConstants.MBIT + 5), eq(2), eq(true), eq((byte) 0x00));
    }

    private File createRomFile(String name) throws IOException {
        Path romPath = tempDir.resolve(name);
        Files.write(romPath, new byte[]{0x01, 0x02, 0x03});
        return romPath.toFile();
    }

    private byte[] createRomData(int size) {
        byte[] data = new byte[size];
        for (int i = 0; i < size; i++) {
            data[i] = (byte) (i % 256);
        }
        return data;
    }

    private SnesRom createLoRom(byte[] data) {
        return new SnesRom(
                data,
                RomType.LoROM,
                0,
                "Test ROM",
                false,
                0,
                0,
                0,
                0x0001,
                0xFFFE
        );
    }

    private SnesRom createHiRom(byte[] data) {
        return new SnesRom(
                data,
                RomType.HiROM,
                0,
                "Test ROM",
                false,
                0,
                0,
                0,
                0x0001,
                0xFFFE
        );
    }

    private SnesRom createExHiRom(byte[] data) {
        return new SnesRom(
                data,
                RomType.HiROM,
                0,
                "Test ROM",
                false,
                0,
                0,
                0,
                0x0001,
                0xFFFE,
                SnesRom.EXTENDED_BASE,
                false,
                false
        );
    }

    @Test
    void testGd3_8MbitHiRom_ForceSplitTo4Mbit() throws IOException {
        File inputRom = createRomFile("test.sfc");
        byte[] romData = createRomData(1024 * 1024);
        SnesRom rom = createHiRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.GD3)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.GD3);

        verify(mockHeaderGenerator, times(2)).generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte());
        verify(mockHeaderGenerator).generateHeader(eq(rom), eq(512 * 1024), eq(0), eq(false), anyByte());
        verify(mockHeaderGenerator).generateHeader(eq(rom), eq(512 * 1024), eq(1), eq(true), anyByte());

        assertEquals(2, parts.size());
        assertEquals("SF8TESXA.078", parts.getFirst().getName());
        assertEquals("SF8TESXB.078", parts.get(1).getName());
    }

    @Test
    void testGd3_8MbitLoRom_NoForceSplit() throws IOException {
        File inputRom = createRomFile("test.sfc");
        byte[] romData = createRomData(1024 * 1024);
        SnesRom rom = createLoRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.GD3)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.GD3);

        verify(mockHeaderGenerator, times(1)).generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte());
        verify(mockHeaderGenerator).generateHeader(eq(rom), eq(1024 * 1024), eq(0), eq(true), anyByte());

        assertEquals(1, parts.size());
        assertEquals("SF8TES.078", parts.getFirst().getName());
    }

    @Test
    void testGd3_16MbitHiRom_BoundaryCase() throws IOException {
        File inputRom = createRomFile("test.sfc");
        byte[] romData = createRomData(2 * 1024 * 1024);
        SnesRom rom = createHiRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.GD3)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.GD3);

        verify(mockHeaderGenerator, times(2)).generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte());
        verify(mockHeaderGenerator).generateHeader(eq(rom), eq(1024 * 1024), eq(0), eq(false), anyByte());
        verify(mockHeaderGenerator).generateHeader(eq(rom), eq(1024 * 1024), eq(1), eq(true), anyByte());

        assertEquals(2, parts.size());
        assertEquals("SF16TESA.078", parts.getFirst().getName());
        assertEquals("SF16TESB.078", parts.get(1).getName());
    }

    @Test
    void testGd3_20MbitHiRom_PadsTo24MbitAndNamesBySizeOfThePaddedImage() throws IOException {
        File inputRom = createRomFile("test.sfc");
        byte[] romData = createRomData(2560 * 1024);
        SnesRom rom = createHiRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.GD3)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.GD3);

        verify(mockHeaderGenerator, times(3)).generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte());
        verify(mockHeaderGenerator).generateHeader(eq(rom), eq(1024 * 1024), eq(0), eq(false), anyByte());
        verify(mockHeaderGenerator).generateHeader(eq(rom), eq(1024 * 1024), eq(1), eq(false), anyByte());
        verify(mockHeaderGenerator).generateHeader(eq(rom), eq(1024 * 1024), eq(2), eq(true), anyByte());

        assertEquals(3, parts.size());
        assertEquals("SF24TESA.078", parts.getFirst().getName());
        assertEquals("SF24TESB.078", parts.get(1).getName());
        assertEquals("SF24TESC.078", parts.get(2).getName());
    }

    @Test
    void testUfo_12MbitHiRom_IrregularChunks() throws IOException {
        File inputRom = createRomFile("test.sfc");
        byte[] romData = createRomData(1536 * 1024);
        SnesRom rom = createHiRom(romData);

        HeaderGenerator spyHeaderGen = spy(HeaderGenerator.class);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.UFO)).thenReturn(spyHeaderGen);
        when(spyHeaderGen.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.UFO);

        assertEquals(4, parts.size(), "12Mbit HiROM UFO should produce 4 parts");

        assertEquals("test.1gm", parts.getFirst().getName());
        assertEquals("test.2gm", parts.get(1).getName());
        assertEquals("test.3gm", parts.get(2).getName());
        assertEquals("test.4gm", parts.get(3).getName());

        verify(spyHeaderGen).generateHeader(eq(rom), eq(512 * 1024), eq(0), eq(false), eq((byte) 0x40));
        verify(spyHeaderGen).generateHeader(eq(rom), eq(256 * 1024), eq(1), eq(false), eq((byte) 0x10));
        verify(spyHeaderGen).generateHeader(eq(rom), eq(512 * 1024), eq(2), eq(false), eq((byte) 0x10));
        verify(spyHeaderGen).generateHeader(eq(rom), eq(256 * 1024), eq(3), eq(true), eq((byte) 0x00));

        assertEquals(512 * 1024 + 512, parts.getFirst().length(), "Part 1: 4Mbit + 512-byte header");
        assertEquals(256 * 1024 + 512, parts.get(1).length(), "Part 2: 2Mbit + 512-byte header");
        assertEquals(512 * 1024 + 512, parts.get(2).length(), "Part 3: 4Mbit + 512-byte header");
        assertEquals(256 * 1024 + 512, parts.get(3).length(), "Part 4: 2Mbit + 512-byte header");
    }

    @Test
    void testUfo_12MbitLoRom_StandardChunks() throws IOException {
        File inputRom = createRomFile("test.sfc");
        byte[] romData = createRomData(1536 * 1024); // 12 Mbit LoROM, not padded
        SnesRom rom = createLoRom(romData);

        HeaderGenerator spyHeaderGen = spy(HeaderGenerator.class);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.UFO)).thenReturn(spyHeaderGen);
        when(spyHeaderGen.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.UFO);

        assertEquals(3, parts.size(), "12Mbit LoROM UFO is cut in 3 standard 4Mbit chunks");

        assertEquals("test.1gm", parts.getFirst().getName());
        assertEquals("test.2gm", parts.get(1).getName());
        assertEquals("test.3gm", parts.get(2).getName());

        verify(spyHeaderGen).generateHeader(eq(rom), eq(512 * 1024), eq(0), eq(false), eq((byte) 0x40));
        verify(spyHeaderGen).generateHeader(eq(rom), eq(512 * 1024), eq(1), eq(false), eq((byte) 0x40));
        verify(spyHeaderGen).generateHeader(eq(rom), eq(512 * 1024), eq(2), eq(true), eq((byte) 0x00));
    }

    @Test
    void testExtendedHiRom48MbitGd3_Accepted() throws IOException {
        File inputRom = createRomFile("test.sfc");
        byte[] romData = createRomData(48 * SnesConstants.MBIT);
        SnesRom rom = createExHiRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);
        when(mockHeaderFactory.get(CopierFormat.GD3)).thenReturn(mockHeaderGenerator);
        when(mockHeaderGenerator.generateHeader(eq(rom), anyInt(), anyInt(), anyBoolean(), anyByte())).thenReturn(new byte[512]);

        List<File> parts = splitter.split(inputRom, tempDir, CopierFormat.GD3);

        assertEquals(6, parts.size());
    }

    @Test
    void testExtendedHiRom48MbitUfo_Rejected() throws IOException {
        File inputRom = createRomFile("test.sfc");
        byte[] romData = createRomData(48 * SnesConstants.MBIT);
        SnesRom rom = createExHiRom(romData);

        when(mockReader.load(eq(inputRom.toPath()), any(CopierFormat.class))).thenReturn(rom);

        assertThrows(UnsupportedHardwareException.class, () -> splitter.split(inputRom, tempDir, CopierFormat.UFO));
    }

    // "SF" + Mbit + 3 characters + part letter, after ucon64 snes.c (name building 1553-1563, part letters
    // 2408-2430). Where ucon64 would write '_' or keep a '-', the name skips the character or pads with X.
    @org.junit.jupiter.params.ParameterizedTest(name = "{0} {1} Mbit part {2}/{3} -> {4}")
    @org.junit.jupiter.params.provider.CsvSource({
            "'Game.sfc',    16, 0, 2, SF16GAMA", // from 10 Mbit on the stem is 7 characters and takes no pad
            "'Game.sfc',     8, 1, 2, SF8GAMXB", // below 10 Mbit: X at index 6, then the part letter
            "'Game.sfc',     4, 0, 1, SF4GAM",   // a single part has no letter
            "'Game.sfc',     9, 1, 2, SF9GAMXB", // the same for a LoROM in parts, where ucon64 has no usable name
            "'ab.sfc',       4, 0, 1, SF4ABX",   // a short name is padded with X; the extension is not part of it
            "'ab.sfc',       8, 1, 2, SF8ABXXB",
            "' a-b_c.sfc',   4, 0, 1, SF4ABC",   // space, dash and underscore are skipped
            "'a.b.sfc',      8, 0, 2, SF8ABXXA", // so is a dot inside the name
            "'Dr. Mario.sfc', 8, 0, 2, SF8DRMXA",
            "'!!!.sfc',      4, 0, 1, SF4XXX",   // nothing usable in the name
            "'sf4abc.sfc',   4, 0, 1, SF4ABC",   // a source already named sf<size> keeps its own name
            "'sf4.sfc',      4, 0, 1, SF4XXX",
            "'sf1abc.sfc',  16, 0, 2, SF16SF1A", // from 10 Mbit on the own name needs 4 matching characters, not 3
            "'.sfc',         4, 0, 1, SF4SFC",   // a leading dot does not start an extension
            "'SF96SFA2',    96, 2, 12, SF96SFAC", // an existing Game Doctor file has no extension
    })
    void gd3PartNameFollowsTheNamingRules(String fileName, int sizeMbit, int partIndex, int totalParts,
                                          String expected) {
        assertEquals(expected,
                NativeRomSplitter.gd3PartName(fileName, sizeMbit * SnesConstants.MBIT, partIndex, totalParts));
    }

    // Whatever the file is called, the name is what the floppy's 8.3 directory entry will hold: letters and
    // digits only, at most 8 of them, with the X of a ROM below 10 Mbit at index 6.
    @net.jqwik.api.Property
    void gd3PartNameIsAlwaysAPlainDosName(
            @net.jqwik.api.ForAll @net.jqwik.api.constraints.StringLength(min = 1, max = 40) String fileName,
            @net.jqwik.api.ForAll @net.jqwik.api.constraints.IntRange(min = 1, max = 96) int sizeMbit,
            @net.jqwik.api.ForAll @net.jqwik.api.constraints.IntRange(min = 0, max = 11) int partIndex) {
        String name = NativeRomSplitter.gd3PartName(fileName, sizeMbit * SnesConstants.MBIT, partIndex, 12);

        assertTrue(name.matches("SF" + sizeMbit + "[A-Z0-9]{3,5}"), name);
        assertTrue(name.length() <= 8, name);
        assertEquals(name + ".078", com.largomodo.floppyconvert.util.DosName.of(name + ".078").value());
        assertEquals((char) ('A' + partIndex), name.charAt(name.length() - 1));
        // Split output is collected by name: the filter must take a part and a single file alike
        String single = NativeRomSplitter.gd3PartName(fileName, sizeMbit * SnesConstants.MBIT, 0, 1);
        assertTrue(CopierFormat.GD3.getSplitPartFilter().test(new File(name + ".078")), name);
        assertTrue(CopierFormat.GD3.getSplitPartFilter().test(new File(single + ".078")), single);
        if (sizeMbit < 10) {
            assertEquals(8, name.length(), name);
            assertEquals('X', name.charAt(6), name);
        }
    }
}
