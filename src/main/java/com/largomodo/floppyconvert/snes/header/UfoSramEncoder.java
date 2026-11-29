package com.largomodo.floppyconvert.snes.header;

import com.largomodo.floppyconvert.snes.SnesRom;

/**
 * UFO format SRAM encoder: bytes 16 and 19 to 23 of the header.
 * <p>
 * Ported from ucon64 {@code snes_ufo} (snes.c 1996-2008, 2031-2033 and 2071-2091). The UFO needs the SRAM
 * mapping controls (A15, A20-A23) at bytes 20 to 22 and the SRAM type at byte 23.
 */
public class UfoSramEncoder implements SramEncoder {

    private static final int CHIPSET_OFFSET = 0x26;

    @Override
    public void encodeSram(byte[] header, SnesRom rom) {
        // The chip comes from the cartridge type byte, as in ucon64: hasDsp() is true for SuperFX and false
        // for the Seta DSP (0xF6).
        int chipset = rom.headerByte(CHIPSET_OFFSET);
        // A SuperFX cartridge has its RAM on the chip, and the header says 0: ucon64 takes it as 32 kB
        // (snes.c 5297).
        boolean superFx = chipset == 0x13 || chipset == 0x14 || chipset == 0x15 || chipset == 0x1A;
        int sramSize = superFx ? 32 * 1024 : rom.sramSize();

        header[16] = (byte) (sramSize > 0 ? 1 : 0);

        int sramCode = 0;
        if (sramSize > 32768) sramCode = 8;
        else if (sramSize > 8192) sramCode = 3;
        else if (sramSize > 2048) sramCode = 2;
        else if (sramSize > 0) sramCode = 1;
        header[19] = (byte) sramCode;

        if (rom.isHiRom()) {
            header[23] = 0;

            if (sramSize > 0) {
                header[21] = 0x0C;
            }
            header[22] = 0x02;
        } else {
            header[23] = 3;

            if (sramSize == 0) {
                if (chipset == 0x03 || chipset == 0x05 || chipset == 0xF6) {
                    header[20] = 1;
                    header[21] = 0x0C;
                } else {
                    header[22] = 2;
                    header[23] = 0;
                }
            } else {
                header[20] = 2;
                header[21] = 0x0F;
                header[22] = 3;
            }
        }
    }
}
