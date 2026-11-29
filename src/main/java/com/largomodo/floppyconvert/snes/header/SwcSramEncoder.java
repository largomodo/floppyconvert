package com.largomodo.floppyconvert.snes.header;

import com.largomodo.floppyconvert.snes.SnesRom;

/**
 * SWC format SRAM encoder: bits 2 and 3 of the emulation byte (header byte 2).
 * <p>
 * Ported from ucon64 {@code snes_ffe} (snes.c 1296-1303): 64 kbit and 16 kbit have a code of their own, no
 * SRAM a third, and every other size is written as 256 kbit, which sets neither bit.
 */
public class SwcSramEncoder implements SramEncoder {

    @Override
    public void encodeSram(byte[] header, SnesRom rom) {
        int sramSize = rom.copierSramSize();

        int sramBits = 0x00;
        if (sramSize == 8 * 1024) {
            sramBits = 0x04;
        } else if (sramSize == 2 * 1024) {
            sramBits = 0x08;
        } else if (sramSize == 0) {
            sramBits = 0x0C;
        }

        header[2] |= (byte) sramBits;
    }
}
