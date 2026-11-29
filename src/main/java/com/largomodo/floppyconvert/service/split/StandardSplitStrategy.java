package com.largomodo.floppyconvert.service.split;

import com.largomodo.floppyconvert.snes.SnesRom;
import com.largomodo.floppyconvert.snes.header.HeaderGenerator;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Fixed-size chunk split policy for FIG, SWC and UFO LoROM. (ref: DL-004)
 * <p>
 * Chunks are 4 Mbit; the last one holds what is left. Last chunk receives chunkFlag 0x00; earlier chunks
 * receive 0x40. FIG and SWC data arrives padded to a power of two (NativeRomSplitter.prepareData), UFO LoROM
 * data as it is in the ROM, which is ucon64's {@code snes_split_ufo} with a part size of 4 Mbit.
 * GD3 has its own policy in Gd3SplitStrategy.
 */
public class StandardSplitStrategy implements SplitStrategy {

    static final int MBIT_4 = 512 * 1024;

    @Override
    public List<File> split(SnesRom rom, byte[] preparedData, HeaderGenerator headerGen,
                            Path workDir, String baseName, FilenameProvider filenameProvider) throws IOException {
        // Every non-GD3 format cuts fixed 4 Mbit chunks.
        int chunkSize = MBIT_4;
        int chunkCount = (int) Math.ceil((double) preparedData.length / chunkSize);
        List<File> parts = new ArrayList<>(chunkCount);

        for (int i = 0; i < chunkCount; i++) {
            int offset = i * chunkSize;
            int length = Math.min(chunkSize, preparedData.length - offset);
            boolean isLastPart = (i == chunkCount - 1);
            byte chunkFlag = (byte) (isLastPart ? 0x00 : 0x40);

            byte[] header = headerGen.generateHeader(rom, length, i, isLastPart, chunkFlag);

            File outputFile = filenameProvider.provide(workDir, baseName, i, chunkCount, rom);
            writeChunk(outputFile, header, preparedData, offset, length);

            parts.add(outputFile);
        }

        return parts;
    }

    static void writeChunk(File outputFile, byte[] header, byte[] data, int offset, int length) throws IOException {
        try (FileChannel channel = FileChannel.open(outputFile.toPath(),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE,
                StandardOpenOption.TRUNCATE_EXISTING)) {
            if (header != null && header.length > 0) {
                channel.write(ByteBuffer.wrap(header));
            }
            channel.write(ByteBuffer.wrap(data, offset, length));
        }
    }
}
