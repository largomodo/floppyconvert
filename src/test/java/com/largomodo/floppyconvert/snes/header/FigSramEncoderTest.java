package com.largomodo.floppyconvert.snes.header;

import com.largomodo.floppyconvert.snes.RomType;
import com.largomodo.floppyconvert.snes.SnesRom;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FigSramEncoderTest {

    private final FigSramEncoder encoder = new FigSramEncoder();

    // Expected bytes are ucon64's: the table in backup/fig.h, and snes_set_fig_header (snes.c 1349) for the
    // combinations the table leaves out. SRAM size in bytes, chip = cartridge type byte of the internal header.
    @ParameterizedTest(name = "{0} SRAM {1} chip {2} -> {3} {4}")
    @CsvSource({
            // fig.h table
            "LoROM,     0, 0x00, 0x77, 0x83",
            "LoROM,  2048, 0x02, 0x00, 0x80",
            "LoROM,  8192, 0x02, 0x00, 0x80",
            "LoROM, 32768, 0x02, 0x00, 0x00",
            "LoROM,     0, 0x03, 0x47, 0x83",
            "LoROM, 32768, 0x15, 0x11, 0x02",
            "HiROM,     0, 0x00, 0x77, 0x83",
            "HiROM,  2048, 0x02, 0xDD, 0x82",
            "HiROM,  8192, 0x02, 0xDD, 0x82",
            "HiROM, 32768, 0x02, 0xDD, 0x02",
            "HiROM,     0, 0x03, 0xF7, 0x83",
            "HiROM,  2048, 0x05, 0xFD, 0x82",
            // Only 2 and 8 kB are the small size: any other size is written as 256 kbit
            "LoROM,  4096, 0x02, 0x00, 0x00",
            "LoROM, 16384, 0x02, 0x00, 0x00",
            "HiROM,  4096, 0x02, 0xDD, 0x02",
            // DSP with SRAM
            "LoROM,  8192, 0x05, 0x40, 0x80",
            "LoROM, 32768, 0x05, 0x40, 0x00",
            "HiROM, 32768, 0x05, 0xFD, 0x02",
            // The Seta DSP counts as a DSP
            "LoROM,     0, 0xF6, 0x47, 0x83",
            // Every SuperFX type gets the one SuperFX pair, whatever the SRAM size in the header
            "LoROM,     0, 0x13, 0x11, 0x02",
            "LoROM,     0, 0x14, 0x11, 0x02",
            "LoROM,  8192, 0x1A, 0x11, 0x02",
            // SuperFX is the whole 0x1x range, not a list of known types, and HiROM makes no difference
            "LoROM,     0, 0x10, 0x11, 0x02",
            "LoROM,     0, 0x1F, 0x11, 0x02",
            "HiROM,  8192, 0x15, 0x11, 0x02",
            "LoROM,     0, 0x20, 0x77, 0x83",
            "LoROM,     0, 0x95, 0x77, 0x83",
            // Neither chip 0x04 nor 1 kB SRAM is a special case
            "LoROM,     0, 0x04, 0x77, 0x83",
            "LoROM,  1024, 0x02, 0x00, 0x00",
            "LoROM, 65536, 0x02, 0x00, 0x00",
            // The DSP types are three exact values
            "LoROM,     0, 0x43, 0x77, 0x83",
            "LoROM,     0, 0xF5, 0x77, 0x83",
            // Other chips (SA-1 0x35, S-DD1 0x45, ...) are not a DSP
            "LoROM, 32768, 0x35, 0x00, 0x00",
            "HiROM,  8192, 0xF9, 0xDD, 0x82",
    })
    void emulationBytesAreUcon64s(RomType type, int sramSize, String chip, String emu1, String emu2) {
        byte[] header = new byte[512];

        encoder.encodeSram(header, rom(type, sramSize, Integer.decode(chip), false));

        assertEquals(emu1 + " " + emu2, String.format("0x%02X 0x%02X", header[4] & 0xFF, header[5] & 0xFF));
    }

    @Test
    void theChipIsReadFromTheCartridgeTypeByteNotFromHasDsp() {
        byte[] header = new byte[512];

        // hasDsp is set for SuperFX and other chips by the reader; a plain cartridge must stay plain.
        encoder.encodeSram(header, rom(RomType.LoROM, 0, 0x00, true));

        assertEquals(0x77, header[4] & 0xFF);
        assertEquals(0x83, header[5] & 0xFF);
    }

    @Test
    void onlyBytes4And5AreWrittenAndTheirOldValueIsReplaced() {
        byte[] header = new byte[512];
        Arrays.fill(header, (byte) 0xFF);

        encoder.encodeSram(header, rom(RomType.LoROM, 32768, 0x02, false));

        byte[] expected = new byte[512];
        Arrays.fill(expected, (byte) 0xFF);
        expected[4] = 0x00;
        expected[5] = 0x00;
        assertEquals(Arrays.toString(expected), Arrays.toString(header));
    }

    // checksum 0x0001 / complement 0xFFFE satisfy the SnesRom invariant. (ref: DL-003)
    static SnesRom rom(RomType type, int sramSize, int chip, boolean hasDsp) {
        return rom(type, sramSize, chip, hasDsp, 1024 * 1024);
    }

    static SnesRom rom(RomType type, int sramSize, int chip, boolean hasDsp, int sizeBytes) {
        byte[] data = new byte[sizeBytes];
        SnesRom rom = new SnesRom(data, type, sramSize, "TEST ROM", hasDsp, 0, 0, 0, 0x0001, 0xFFFE);
        data[rom.headerOffset() + 0x26] = (byte) chip;
        return new SnesRom(data, type, sramSize, "TEST ROM", hasDsp, 0, 0, 0, 0x0001, 0xFFFE);
    }
}
