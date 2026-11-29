package com.largomodo.floppyconvert.snes.header;

import com.largomodo.floppyconvert.snes.SnesConstants;
import com.largomodo.floppyconvert.snes.SnesInterleaver;
import com.largomodo.floppyconvert.snes.SnesRom;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Header generator for Super UFO format.
 * <p>
 * Logic ported from {@code snes.c} (snes_ufo).
 * UFO headers are 512 bytes.
 * For splits, ucon64 {@code snes_split_ufo} generates headers for every part.
 */
public class UfoHeaderGenerator implements HeaderGenerator {

    private final SramEncoder sramEncoder;

    public UfoHeaderGenerator() {
        this.sramEncoder = new UfoSramEncoder();
    }

    @Override
    public byte[] generateHeader(SnesRom rom, int partSize, int splitPartIndex, boolean isLastPart, byte chunkFlag) {
        byte[] header = new byte[HEADER_SIZE];
        Arrays.fill(header, (byte) 0);

        // Bytes 0-1: per-part block count; byte 17 uses total ROM size (dual-source requirement). (ref: DL-002)
        HeaderGenerator.encodeBlockCount(header, partSize);

        // 2: Multi-file flag from lookup table (UFO HiROM irregular chunk support)
        // 0x40 and 0x10 = another part follows (which of the two is UfoHiRomChunker's table), 0x00 = last
        header[2] = chunkFlag;

        // 8-15: "SUPERUFO"
        byte[] id = "SUPERUFO".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(id, 0, header, 8, id.length);

        // Byte 17 is the size of the whole image in Mbit (the hardware selects its memory map by it): for a
        // HiROM the padded size, for a LoROM the ROM as it is (ucon64 snes_ufo, snes.c 2026 and 2069).
        int imageSize = rom.isHiRom() ? SnesInterleaver.ufoHiRomSize(rom.rawData().length) : rom.rawData().length;
        header[17] = (byte) (imageSize / SnesConstants.MBIT);

        // 18: Bank Type (0=HiROM, 1=LoROM)
        header[18] = (byte) (rom.isHiRom() ? 0 : 1);

        sramEncoder.encodeSram(header, rom);

        return header;
    }
}