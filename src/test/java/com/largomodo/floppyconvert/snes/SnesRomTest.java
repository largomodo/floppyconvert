// All SnesRom constructor call sites use checksum=0x0001, complement=0xFFFE:
// the pair satisfies the arithmetic invariant (checksum+complement)&0xFFFF==0xFFFF. (ref: DL-003)
package com.largomodo.floppyconvert.snes;

import net.jqwik.api.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.*;

class SnesRomTest {

    @Test
    void testConstructorCreatesValidRom() {
        byte[] data = new byte[4 * 1024 * 1024];
        SnesRom rom = new SnesRom(data, RomType.LoROM, 0, "TEST TITLE", false, (byte) 0, (byte) 0, (byte) 0, 0x0001, 0xFFFE);

        assertNotNull(rom);
        assertEquals(RomType.LoROM, rom.type());
        assertEquals("TEST TITLE", rom.title());
    }

    @Test
    void testNullRawDataThrowsNPE() {
        assertThrows(NullPointerException.class, () ->
                new SnesRom(null, RomType.LoROM, 0, "TITLE", false, (byte) 0, (byte) 0, (byte) 0, 0x0001, 0xFFFE)
        );
    }

    @Test
    void testNullRomTypeThrowsNPE() {
        byte[] data = new byte[1024];
        assertThrows(NullPointerException.class, () ->
                new SnesRom(data, null, 0, "TITLE", false, (byte) 0, (byte) 0, (byte) 0, 0x0001, 0xFFFE)
        );
    }

    @Test
    void testNullTitleThrowsNPE() {
        byte[] data = new byte[1024];
        assertThrows(NullPointerException.class, () ->
                new SnesRom(data, RomType.LoROM, 0, null, false, (byte) 0, (byte) 0, (byte) 0, 0x0001, 0xFFFE)
        );
    }

    @Test
    void testIsHiRomReturnsTrueForHiROM() {
        byte[] data = new byte[1024];
        SnesRom rom = new SnesRom(data, RomType.HiROM, 0, "TITLE", false, (byte) 0, (byte) 0, (byte) 0, 0x0001, 0xFFFE);
        assertTrue(rom.isHiRom());
    }

    @Test
    void testExtendedHiRomIsHiRomWithExtendedHeader() {
        byte[] data = new byte[1024];
        SnesRom rom = new SnesRom(data, RomType.HiROM, 0, "TITLE", false, 0, 0, 0, 0x0001, 0xFFFE,
                SnesRom.EXTENDED_BASE, false, false);
        assertTrue(rom.isHiRom());
        assertTrue(rom.isExtended());
        assertEquals(SnesRom.EXTENDED_BASE + 0xFFB0, rom.headerOffset());
    }

    @Test
    void testExtendedLoRomHeaderOffset() {
        byte[] data = new byte[1024];
        SnesRom rom = new SnesRom(data, RomType.LoROM, 0, "TITLE", false, 0, 0, 0, 0x0001, 0xFFFE,
                SnesRom.EXTENDED_BASE, false, false);
        assertFalse(rom.isHiRom());
        assertEquals(SnesRom.EXTENDED_BASE + 0x7FB0, rom.headerOffset());
    }

    @Test
    void testInvalidHeaderBaseThrowsIllegalArgumentException() {
        byte[] data = new byte[1024];
        assertThrows(IllegalArgumentException.class, () ->
                new SnesRom(data, RomType.HiROM, 0, "TITLE", false, 0, 0, 0, 0x0001, 0xFFFE, 0x1000, false, false));
    }

    @Test
    void testHeaderBytesAreReadRelativeToTheHeaderOffset() {
        byte[] data = new byte[0x10000];
        data[0xFFB0 + 0x26] = 0x05;
        SnesRom rom = new SnesRom(data, RomType.HiROM, 0, "TITLE", false, 0, 0, 0, 0x0001, 0xFFFE);
        assertEquals(0x05, rom.headerByte(0x26));
        assertThrows(IllegalStateException.class, () -> rom.headerBytes(0x60, 1));
    }

    @Test
    void testEqualsDistinguishesHeaderBase() {
        byte[] data = new byte[]{1, 2, 3};
        SnesRom base = new SnesRom(data, RomType.HiROM, 0, "TITLE", false, 0, 0, 0, 0x0001, 0xFFFE);
        SnesRom extended = new SnesRom(data, RomType.HiROM, 0, "TITLE", false, 0, 0, 0, 0x0001, 0xFFFE,
                SnesRom.EXTENDED_BASE, false, false);
        assertNotEquals(base, extended);
    }

    @Test
    void testIsHiRomReturnsFalseForLoROM() {
        byte[] data = new byte[1024];
        SnesRom rom = new SnesRom(data, RomType.LoROM, 0, "TITLE", false, (byte) 0, (byte) 0, (byte) 0, 0x0001, 0xFFFE);
        assertFalse(rom.isHiRom());
    }

    @Test
    void testEqualsAndHashCode() {
        byte[] data1 = new byte[]{1, 2, 3};
        byte[] data2 = new byte[]{1, 2, 3};

        SnesRom rom1 = new SnesRom(data1, RomType.LoROM, 0, "TITLE", false, (byte) 0, (byte) 0, (byte) 0, 0x0001, 0xFFFE);
        SnesRom rom2 = new SnesRom(data2, RomType.LoROM, 0, "TITLE", false, (byte) 0, (byte) 0, (byte) 0, 0x0001, 0xFFFE);

        assertEquals(rom1, rom2);
        assertEquals(rom1.hashCode(), rom2.hashCode());
    }

    @Property
    void validChecksumComplementPairConstructsSuccessfully(
            @ForAll("validPairs") int checksum) {
        int complement = 0xFFFF - checksum;
        byte[] data = new byte[1024];
        assertDoesNotThrow(() -> new SnesRom(data, RomType.LoROM, 0, "TITLE", false, 0, 0, 0, checksum, complement));
    }

    @Property
    // The specific type matters: SnesFailureClassifier maps it to CHECKSUM, a plain IllegalArgumentException to OTHER.
    void invalidChecksumComplementPairThrowsInvalidChecksumException(
            @ForAll("invalidPairs") int checksum) {
        int complement = 0;
        byte[] data = new byte[1024];
        assertThrows(InvalidChecksumException.class,
                () -> new SnesRom(data, RomType.LoROM, 0, "TITLE", false, 0, 0, 0, checksum, complement));
    }

    @Provide
    Arbitrary<Integer> validPairs() {
        return Arbitraries.integers().between(1, 0xFFFE);
    }

    @Provide
    Arbitrary<Integer> invalidPairs() {
        // checksum != 0 and complement == 0 ensures sum != 0xFFFF
        return Arbitraries.integers().between(1, 0xFFFE);
    }

    // The cartridge facts every copier header uses, as ucon64 reads them: rom_type 3, 5 and 0xf6 are a DSP
    // (snes.c 1365), and types 0x13, 0x14, 0x15 and 0x1a have 32 kB of RAM on the chip whatever the header
    // says (snes.c 5297). Columns: chip, header SRAM size, usesDsp, hasSuperFxRam, copierSramSize.
    @org.junit.jupiter.params.ParameterizedTest(name = "chip {0} SRAM {1}")
    @org.junit.jupiter.params.provider.CsvSource({
            "0x00,     0, false, false,     0",
            "0x02,  8192, false, false,  8192",
            "0x03,     0, true,  false,     0",
            "0x05,  2048, true,  false,  2048",
            "0xF6,     0, true,  false,     0",
            "0x04,     0, false, false,     0",
            "0xF5,     0, false, false,     0",
            "0x43,     0, false, false,     0",
            "0x13,     0, false, true,  32768",
            "0x14,     0, false, true,  32768",
            "0x15,  8192, false, true,  32768",
            "0x1A, 65536, false, true,  32768",
            "0x10,     0, false, false,     0",
            "0x12,  8192, false, false,  8192",
            "0x16,     0, false, false,     0",
            "0x1F,     0, false, false,     0",
            "0x35, 65536, false, false, 65536",
    })
    void cartridgeFactsAreUcon64s(String chip, int sramSize, boolean usesDsp, boolean superFxRam, int copierSram) {
        for (RomType type : RomType.values()) {
            byte[] data = new byte[0x10000];
            data[(type == RomType.HiROM ? 0xFFB0 : 0x7FB0) + 0x26] = (byte) (int) Integer.decode(chip);
            // hasDsp is set the wrong way round on purpose: none of the three may follow it
            SnesRom rom = new SnesRom(data, type, sramSize, "TEST ROM", !usesDsp, 0, 0, 0, 0x0001, 0xFFFE);

            assertEquals(Integer.decode(chip), rom.chipset(), type + " chipset");
            assertEquals(usesDsp, rom.usesDsp(), type + " usesDsp");
            assertEquals(superFxRam, rom.hasSuperFxRam(), type + " hasSuperFxRam");
            assertEquals(copierSram, rom.copierSramSize(), type + " copierSramSize");
        }
    }
}
