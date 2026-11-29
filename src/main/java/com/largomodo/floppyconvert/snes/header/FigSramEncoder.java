package com.largomodo.floppyconvert.snes.header;

import com.largomodo.floppyconvert.snes.SnesRom;

/**
 * FIG format SRAM encoder: the emulation bytes 4 and 5 of the header.
 * <p>
 * Ported from ucon64 {@code snes_set_fig_header} (snes.c 1349); the resulting values are the table in
 * ucon64's {@code backup/fig.h}. The bytes depend on the mapping, the SRAM size and the chip of the cartridge.
 */
public class FigSramEncoder implements SramEncoder {

    private static final int CHIPSET_OFFSET = 0x26;

    @Override
    public void encodeSram(byte[] header, SnesRom rom) {
        // The chip comes from the cartridge type byte, as in ucon64: hasDsp() is true for SuperFX and false
        // for the Seta DSP (0xF6), so it would pick the wrong bytes for both.
        int chipset = rom.headerByte(CHIPSET_OFFSET);

        int emu1 = 0;
        int emu2 = 0;

        if ((chipset & 0xF0) == 0x10) {
            // SuperFX: one fixed pair, whatever the mapping and SRAM size
            emu1 = 0x11;
            emu2 = 0x02;
        } else {
            boolean usesDsp = chipset == 0x03 || chipset == 0x05 || chipset == 0xF6;
            int sramSize = rom.sramSize();

            // The Pro Fighter does not tell 16 kbit from 64 kbit SRAM. Every other size but 0 is written as
            // 256 kbit, which leaves both bytes 0.
            if (sramSize == 8 * 1024 || sramSize == 2 * 1024) {
                emu2 = 0x80;
            } else if (sramSize == 0) {
                emu1 = 0x77;
                emu2 = 0x83;
            }

            if (rom.isHiRom()) {
                emu2 |= 0x02;
                if (usesDsp) {
                    emu1 |= 0xF0;
                }
                if (sramSize != 0) {
                    emu1 |= 0xDD;
                }
            } else if (usesDsp) {
                emu1 = (emu1 & 0x0F) | 0x40;
            }
        }

        header[4] = (byte) emu1;
        header[5] = (byte) emu2;
    }
}
