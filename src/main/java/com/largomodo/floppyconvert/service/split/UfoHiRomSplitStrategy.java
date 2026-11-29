package com.largomodo.floppyconvert.service.split;

import com.largomodo.floppyconvert.service.split.UfoHiRomChunker.UfoChunk;
import com.largomodo.floppyconvert.snes.SnesConstants;
import com.largomodo.floppyconvert.snes.SnesInterleaver;
import com.largomodo.floppyconvert.snes.SnesRom;
import com.largomodo.floppyconvert.snes.UnsupportedHardwareException;
import com.largomodo.floppyconvert.snes.header.HeaderGenerator;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Super UFO HiROM path: padded to the next Mbit and interleaved (SnesInterleaver.interleaveUfoHiRom), then
 * cut in the part sizes and flags of UfoHiRomChunker.
 * <p>
 * Port of the HiROM branches of ucon64 {@code snes_ufo} and {@code snes_split_ufo}, which refuses a HiROM above
 * 32 Mbit (snes.c 2526).
 */
public class UfoHiRomSplitStrategy implements SplitStrategy {

    private static final int MAX_SIZE = 32 * SnesConstants.MBIT;

    private final SnesInterleaver interleaver;

    public UfoHiRomSplitStrategy(SnesInterleaver interleaver) {
        this.interleaver = interleaver;
    }

    @Override
    public SplitImage prepare(SnesRom rom, File source, HeaderGenerator formatHeaders) {
        int size = rom.rawData().length;
        if (size > MAX_SIZE) {
            // Rounded up, so that a ROM a few bytes over the limit does not read "ROM is 32 Mbit"
            int sizeMbit = (size + SnesConstants.MBIT - 1) / SnesConstants.MBIT;
            throw new UnsupportedHardwareException(
                    String.format(Locale.ROOT,
                            "UFO hardware does not support HiROM > 32Mbit: ROM is %d Mbit", sizeMbit));
        }
        byte[] image = interleaver.interleaveUfoHiRom(rom.rawData());
        return new SplitImage(rom, image, formatHeaders, image.length);
    }

    @Override
    public List<File> split(SplitImage image, Path workDir, String baseName, FilenameProvider filenameProvider)
            throws IOException {
        SnesRom rom = image.rom();
        byte[] preparedData = image.data();
        HeaderGenerator headerGen = image.headers();
        int totalSizeMbit = preparedData.length / SnesConstants.MBIT;
        List<UfoChunk> chunks = UfoHiRomChunker.computeChunks(totalSizeMbit);
        List<File> parts = new ArrayList<>(chunks.size());

        int offset = 0;
        for (int i = 0; i < chunks.size(); i++) {
            UfoChunk chunk = chunks.get(i);
            int chunkBytes = chunk.sizeMbit() * SnesConstants.MBIT;
            int length = Math.min(chunkBytes, preparedData.length - offset);
            boolean isLastPart = (i == chunks.size() - 1);

            byte[] header = headerGen.generateHeader(rom, length, i, isLastPart, chunk.flag());

            File outputFile = filenameProvider.provide(workDir, baseName, i, chunks.size(), rom);
            StandardSplitStrategy.writeChunk(outputFile, header, preparedData, offset, length);

            parts.add(outputFile);
            offset += length;
        }

        return parts;
    }
}
