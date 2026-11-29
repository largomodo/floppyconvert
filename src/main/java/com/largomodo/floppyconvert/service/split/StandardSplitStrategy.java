package com.largomodo.floppyconvert.service.split;

import com.largomodo.floppyconvert.snes.SnesConstants;
import com.largomodo.floppyconvert.snes.SnesRom;
import com.largomodo.floppyconvert.snes.UnsupportedHardwareException;
import com.largomodo.floppyconvert.snes.header.HeaderGenerator;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The plain path of FIG, SWC and UFO LoROM: the ROM as it is, cut in 4 Mbit parts.
 * <p>
 * This is ucon64's {@code snes_split_smc} and the LoROM branch of {@code snes_split_ufo} with a part size of
 * 4 Mbit: the data is not padded, the last part holds what is left, and a ROM that needs more than 9 parts
 * is refused (the part number is one digit of the file name). Last chunk receives chunkFlag 0x00; earlier
 * chunks receive 0x40. GD3 and UFO HiROM have paths of their own.
 */
public class StandardSplitStrategy implements SplitStrategy {

    static final int MBIT_4 = 512 * 1024;
    static final int MAX_PARTS = 9;

    @Override
    public SplitImage prepare(SnesRom rom, File source, HeaderGenerator formatHeaders) {
        int parts = partCount(rom.rawData().length);
        if (parts > MAX_PARTS) {
            throw new UnsupportedHardwareException(String.format(Locale.ROOT,
                    "ROM needs %d parts of 4 Mbit; at most %d parts (%d Mbit) fit",
                    parts, MAX_PARTS, MAX_PARTS * MBIT_4 / SnesConstants.MBIT));
        }
        return new SplitImage(rom, rom.rawData(), formatHeaders, rom.rawData().length);
    }

    private static int partCount(int size) {
        return (size + MBIT_4 - 1) / MBIT_4;
    }

    @Override
    public List<File> split(SplitImage image, Path workDir, String baseName, FilenameProvider filenameProvider)
            throws IOException {
        SnesRom rom = image.rom();
        byte[] preparedData = image.data();
        HeaderGenerator headerGen = image.headers();
        int chunkSize = MBIT_4;
        int chunkCount = partCount(preparedData.length);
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
                writeFully(channel, ByteBuffer.wrap(header));
            }
            writeFully(channel, ByteBuffer.wrap(data, offset, length));
        }
    }

    // A channel may take fewer bytes than it is given
    private static void writeFully(FileChannel channel, ByteBuffer buffer) throws IOException {
        while (buffer.hasRemaining()) {
            channel.write(buffer);
        }
    }
}
