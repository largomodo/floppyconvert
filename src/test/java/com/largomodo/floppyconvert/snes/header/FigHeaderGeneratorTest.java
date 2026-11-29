// createRom helpers use checksum=0x0001, complement=0xFFFE to satisfy the SnesRom invariant. (ref: DL-003)
package com.largomodo.floppyconvert.snes.header;

import com.largomodo.floppyconvert.snes.RomType;
import com.largomodo.floppyconvert.snes.SnesRom;
import com.largomodo.floppyconvert.snes.generators.RomDataGenerator;
import net.jqwik.api.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FigHeaderGeneratorTest {

    private final FigHeaderGenerator generator = new FigHeaderGenerator();

    @Property(tries = 100)
    void headerSizeIsAlways512Bytes(@ForAll("anyRom") SnesRom rom,
                                    @ForAll int splitPartIndex,
                                    @ForAll boolean isLastPart) {
        byte[] header = generator.generateHeader(rom, 512 * 1024, splitPartIndex, isLastPart, (byte) 0x00);
        assertEquals(512, header.length, "FIG header must always be exactly 512 bytes");
    }

    @Property(tries = 100)
    void hiRomFlagIsSetForHiRomRoms(@ForAll("hiRomRom") SnesRom rom) {
        byte[] header = generator.generateHeader(rom, 512 * 1024, 0, true, (byte) 0x00);
        assertEquals((byte) 0x80, header[3], "HiROM flag should be 0x80 at offset 3");
    }

    @Property(tries = 100)
    void hiRomFlagIsNotSetForLoRomRoms(@ForAll("loRomRom") SnesRom rom) {
        byte[] header = generator.generateHeader(rom, 512 * 1024, 0, true, (byte) 0x00);
        assertEquals((byte) 0x00, header[3], "HiROM flag should be 0x00 for LoROM at offset 3");
    }

    @Property(tries = 100)
    void multiFileFlag0x40WhenNotLastPart(@ForAll("anyRom") SnesRom rom) {
        byte[] header = generator.generateHeader(rom, 512 * 1024, 0, false, (byte) 0x00);
        assertEquals((byte) 0x40, header[2], "Multi-file flag should be 0x40 when not last part");
    }

    @Property(tries = 100)
    void multiFileFlag0x00WhenLastPart(@ForAll("anyRom") SnesRom rom) {
        byte[] header = generator.generateHeader(rom, 512 * 1024, 0, true, (byte) 0x00);
        assertEquals((byte) 0x00, header[2], "Multi-file flag should be 0x00 when last part");
    }

    @Property(tries = 100)
    void sizeFieldContainsCorrectBlockCount(@ForAll("anyRom") SnesRom rom) {
        int partSize = 512 * 1024;
        byte[] header = generator.generateHeader(rom, partSize, 0, true, (byte) 0x00);

        int blocks = partSize / 8192;
        int headerBlocks = (header[0] & 0xFF) | ((header[1] & 0xFF) << 8);

        assertEquals(blocks, headerBlocks, "Size field should contain part size in 8KB blocks");
    }

    @Test
    void blockCountOfA4MbitPartNeedsTheHighByte() {
        SnesRom rom = FigSramEncoderTest.rom(RomType.LoROM, 0, 0x00, false);

        byte[] header = generator.generateHeader(rom, 4 * 1024 * 1024, 0, true, (byte) 0x00);

        // 4 MB in 8 kB blocks is 512 = 0x0200, low byte first
        assertEquals(0x00, header[0]);
        assertEquals(0x02, header[1]);
    }

    @Test
    void emulationBytesComeFromTheSramEncoder() {
        // HiROM with 8 kB SRAM, first of several parts of 512 kB: 64 blocks, more files, HiROM, DD 82
        SnesRom rom = FigSramEncoderTest.rom(RomType.HiROM, 8192, 0x02, false);

        byte[] header = generator.generateHeader(rom, 512 * 1024, 0, false, (byte) 0x00);

        byte[] expected = new byte[512];
        expected[0] = 0x40;
        expected[2] = 0x40;
        expected[3] = (byte) 0x80;
        expected[4] = (byte) 0xDD;
        expected[5] = (byte) 0x82;
        assertArrayEquals(expected, header);
    }

    @Property(tries = 100)
    void headerGeneratedForAllSplitParts(@ForAll("anyRom") SnesRom rom,
                                         @ForAll("splitPartIndex") int splitPartIndex) {
        byte[] header = generator.generateHeader(rom, 512 * 1024, splitPartIndex, false, (byte) 0x00);

        assertEquals(512, header.length,
                "FIG header should be generated for ALL parts (index " + splitPartIndex + ")");

        assertNotEquals(0, header[0],
                "Header should contain valid size data for part " + splitPartIndex);
    }

    @Test
    void chronoTriggerHeaderHasCorrectSize() {
        byte[] romData = new byte[4 * 1024 * 1024];
        int partSize = 512 * 1024;
        SnesRom rom = new SnesRom(romData, RomType.HiROM, 8192, "CHRONO TRIGGER",
                false, 0x01, 0x00, 0x00, 0x0001, 0xFFFE);

        byte[] header = generator.generateHeader(rom, partSize, 0, true, (byte) 0x00);

        assertEquals(512, header.length);

        int blocks = partSize / 8192;
        int headerBlocks = (header[0] & 0xFF) | ((header[1] & 0xFF) << 8);
        assertEquals(blocks, headerBlocks, "512KB part should have 64 blocks (512KB / 8KB)");
    }

    @Test
    void headerContainsValidDataForFirstPart() {
        byte[] romData = new byte[2 * 1024 * 1024];
        SnesRom rom = new SnesRom(romData, RomType.LoROM, 0, "TEST ROM",
                false, 0x01, 0x00, 0x00, 0x0001, 0xFFFE);

        byte[] header = generator.generateHeader(rom, 512 * 1024, 0, false, (byte) 0x00);

        assertEquals(512, header.length);
        assertEquals((byte) 0x40, header[2], "First part should have multi-file flag");
        assertEquals((byte) 0x00, header[3], "LoROM should have HiROM flag = 0x00");
    }

    @Test
    void headerContainsValidDataForLastPart() {
        byte[] romData = new byte[2 * 1024 * 1024];
        SnesRom rom = new SnesRom(romData, RomType.HiROM, 8192, "TEST ROM",
                false, 0x01, 0x00, 0x00, 0x0001, 0xFFFE);

        byte[] header = generator.generateHeader(rom, 512 * 1024, 2, true, (byte) 0x00);

        assertEquals(512, header.length);
        assertEquals((byte) 0x00, header[2], "Last part should have multi-file flag = 0x00");
        assertEquals((byte) 0x80, header[3], "HiROM should have HiROM flag = 0x80");
    }

    @Provide
    Arbitrary<SnesRom> anyRom() {
        return Arbitraries.oneOf(loRomRom(), hiRomRom());
    }

    @Provide
    Arbitrary<SnesRom> loRomRom() {
        return RomDataGenerator.loRomData().map(this::createLoRomFromData);
    }

    @Provide
    Arbitrary<SnesRom> hiRomRom() {
        return RomDataGenerator.hiRomData().map(this::createHiRomFromData);
    }

    @Provide
    Arbitrary<Integer> splitPartIndex() {
        return Arbitraries.integers().between(0, 10);
    }

    private SnesRom createLoRomFromData(byte[] data) {
        return new SnesRom(data, RomType.LoROM, 0, "TEST ROM", false, 0x01, 0x00, 0x00, 0x0001, 0xFFFE);
    }

    private SnesRom createHiRomFromData(byte[] data) {
        return new SnesRom(data, RomType.HiROM, 0, "TEST ROM", false, 0x01, 0x00, 0x00, 0x0001, 0xFFFE);
    }
}
