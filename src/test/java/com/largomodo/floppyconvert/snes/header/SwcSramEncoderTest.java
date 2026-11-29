package com.largomodo.floppyconvert.snes.header;

import com.largomodo.floppyconvert.snes.RomType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SwcSramEncoderTest {

    private final SwcSramEncoder encoder = new SwcSramEncoder();

    // Expected bits are worked out from ucon64 snes_ffe (snes.c 1296-1303) and the SuperFX rule of snes_init
    // (snes.c 5297). SRAM size in bytes, chip = cartridge type byte of the internal header.
    @ParameterizedTest(name = "{0} SRAM {1} chip {2} -> {3}")
    @CsvSource({
            "LoROM,     0, 0x00, 0x0C",
            "LoROM,  2048, 0x02, 0x08",
            "LoROM,  8192, 0x02, 0x04",
            "LoROM, 32768, 0x02, 0x00",
            // only 2 and 8 kB have a code of their own: any other size is written as 256 kbit
            "LoROM,  1024, 0x02, 0x00",
            "LoROM,  4096, 0x02, 0x00",
            "LoROM, 16384, 0x02, 0x00",
            "LoROM, 65536, 0x02, 0x00",
            // the mapping and a DSP make no difference
            "HiROM,     0, 0x00, 0x0C",
            "HiROM,  8192, 0x02, 0x04",
            "LoROM,     0, 0x03, 0x0C",
            // SuperFX counts as 32 kB whatever the header says
            "LoROM,     0, 0x13, 0x00",
            "LoROM,     0, 0x14, 0x00",
            "LoROM,     0, 0x15, 0x00",
            "LoROM,     0, 0x1A, 0x00",
            "LoROM,  8192, 0x15, 0x00",
            // ... but only those four types
            "LoROM,     0, 0x10, 0x0C",
            "LoROM,     0, 0x12, 0x0C",
            "LoROM,     0, 0x16, 0x0C",
            "LoROM,     0, 0x19, 0x0C",
            "LoROM,     0, 0x1F, 0x0C",
    })
    void sramBitsAreUcon64s(RomType type, int sramSize, String chip, String expected) {
        byte[] header = new byte[512];

        encoder.encodeSram(header, FigSramEncoderTest.rom(type, sramSize, Integer.decode(chip), false));

        assertEquals(expected, String.format("0x%02X", header[2] & 0xFF));
    }

    @Test
    void onlyTheSramBitsOfByte2AreWrittenAndItsOtherBitsStay() {
        byte[] header = new byte[512];
        header[2] = 0x70;

        encoder.encodeSram(header, FigSramEncoderTest.rom(RomType.LoROM, 2048, 0x02, false));

        byte[] expected = new byte[512];
        expected[2] = 0x78;
        assertEquals(Arrays.toString(expected), Arrays.toString(header));
    }
}
