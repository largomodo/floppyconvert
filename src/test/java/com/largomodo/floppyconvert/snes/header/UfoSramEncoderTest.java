package com.largomodo.floppyconvert.snes.header;

import com.largomodo.floppyconvert.snes.RomType;
import com.largomodo.floppyconvert.snes.SnesRom;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UfoSramEncoderTest {

    private final UfoSramEncoder encoder = new UfoSramEncoder();

    // Expected bytes are worked out from ucon64 snes_ufo (snes.c 1996-2008, 2031-2033, 2071-2091) and the
    // SuperFX rule of snes_init (snes.c 5297). SRAM size in bytes, chip = cartridge type byte of the internal
    // header. Expected: bytes 16 (uses SRAM), 19 (size code), 20 (A15), 21 (A20/A21), 22 (A22/A23), 23 (type).
    @ParameterizedTest(name = "{0} SRAM {1} chip {2} -> {3}")
    @CsvSource({
            // LoROM without SRAM
            "LoROM,     0, 0x00, 00 00 00 00 02 00",
            // ... and a DSP: the three DSP types, and nothing that only looks like one
            "LoROM,     0, 0x03, 00 00 01 0C 00 03",
            "LoROM,     0, 0x05, 00 00 01 0C 00 03",
            "LoROM,     0, 0xF6, 00 00 01 0C 00 03",
            "LoROM,     0, 0x04, 00 00 00 00 02 00",
            "LoROM,     0, 0x43, 00 00 00 00 02 00",
            "LoROM,     0, 0xF5, 00 00 00 00 02 00",
            // LoROM with SRAM: the size code steps at 2, 8 and 32 kB
            "LoROM,  1024, 0x02, 01 01 02 0F 03 03",
            "LoROM,  2048, 0x02, 01 01 02 0F 03 03",
            "LoROM,  4096, 0x02, 01 02 02 0F 03 03",
            "LoROM,  8192, 0x02, 01 02 02 0F 03 03",
            "LoROM, 16384, 0x02, 01 03 02 0F 03 03",
            "LoROM, 32768, 0x02, 01 03 02 0F 03 03",
            "LoROM, 65536, 0x02, 01 08 02 0F 03 03",
            // a DSP makes no difference once there is SRAM
            "LoROM,  8192, 0x05, 01 02 02 0F 03 03",
            // SuperFX counts as 32 kB SRAM whatever the header says
            "LoROM,     0, 0x13, 01 03 02 0F 03 03",
            "LoROM,     0, 0x14, 01 03 02 0F 03 03",
            "LoROM,     0, 0x15, 01 03 02 0F 03 03",
            "LoROM,     0, 0x1A, 01 03 02 0F 03 03",
            "LoROM,  8192, 0x15, 01 03 02 0F 03 03",
            "LoROM, 65536, 0x15, 01 03 02 0F 03 03",
            // ... but only those four types
            "LoROM,     0, 0x10, 00 00 00 00 02 00",
            "LoROM,     0, 0x1F, 00 00 00 00 02 00",
            "LoROM,     0, 0x12, 00 00 00 00 02 00",
            "LoROM,     0, 0x16, 00 00 00 00 02 00",
            "LoROM,     0, 0x19, 00 00 00 00 02 00",
            // ... on either mapping
            "HiROM,     0, 0x15, 01 03 00 0C 02 00",
            // HiROM: A20/A21 with SRAM only, and a DSP makes no difference
            "HiROM,     0, 0x00, 00 00 00 00 02 00",
            "HiROM,     0, 0x03, 00 00 00 00 02 00",
            "HiROM,  2048, 0x02, 01 01 00 0C 02 00",
            "HiROM,  8192, 0x02, 01 02 00 0C 02 00",
            "HiROM,  8192, 0x05, 01 02 00 0C 02 00",
            "HiROM, 32768, 0x02, 01 03 00 0C 02 00",
            "HiROM, 65536, 0x02, 01 08 00 0C 02 00",
    })
    void sramBytesAreUcon64s(RomType type, int sramSize, String chip, String expected) {
        byte[] header = new byte[512];

        encoder.encodeSram(header, FigSramEncoderTest.rom(type, sramSize, Integer.decode(chip), false));

        assertEquals(expected, String.format("%02X %02X %02X %02X %02X %02X",
                header[16], header[19], header[20], header[21], header[22], header[23]));
    }

    @Test
    void theChipIsReadFromTheCartridgeTypeByteNotFromHasDsp() {
        byte[] header = new byte[512];

        // hasDsp is set for SuperFX and other chips by the reader; a plain cartridge must stay plain.
        encoder.encodeSram(header, FigSramEncoderTest.rom(RomType.LoROM, 0, 0x00, true));

        assertEquals(0, header[20]);
        assertEquals(0, header[21]);
        assertEquals(2, header[22]);
        assertEquals(0, header[23]);
    }

    @Test
    void onlyTheSramBytesAreWritten() {
        byte[] header = new byte[512];

        encoder.encodeSram(header, FigSramEncoderTest.rom(RomType.LoROM, 8192, 0x02, false));

        byte[] expected = new byte[512];
        expected[16] = 1;
        expected[19] = 2;
        expected[20] = 2;
        expected[21] = 0x0F;
        expected[22] = 3;
        expected[23] = 3;
        assertEquals(Arrays.toString(expected), Arrays.toString(header));
    }
}
