package com.largomodo.floppyconvert.snes.header;

import com.largomodo.floppyconvert.snes.SnesRom;

/**
 * GD3 format SRAM encoder: byte 16 of the header.
 * <p>
 * Ported from ucon64 {@code snes_set_gd3_header} (snes.c 1574-1579): 0x81 for 64 kbit (8 kB), 0x82 for 16 kbit
 * (2 kB), 0x80 for none and for every other size.
 */
public class Gd3SramEncoder implements SramEncoder {

    @Override
    public void encodeSram(byte[] header, SnesRom rom) {
        if (rom.copierSramSize() == 8192) {
            header[16] = (byte) 0x81;
        } else if (rom.copierSramSize() == 2048) {
            header[16] = (byte) 0x82;
        } else {
            header[16] = (byte) 0x80;
        }
    }
}
