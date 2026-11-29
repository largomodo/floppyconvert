// Unit tests for UfoHiRomSplitStrategy: chunk sequence matches lookup table, flags, byte output.
package com.largomodo.floppyconvert.service.split;

import com.largomodo.floppyconvert.snes.RomType;
import com.largomodo.floppyconvert.snes.SnesConstants;
import com.largomodo.floppyconvert.snes.SnesRom;
import com.largomodo.floppyconvert.snes.header.HeaderGenerator;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UfoHiRomSplitStrategyTest {

    private final UfoHiRomSplitStrategy strategy = new UfoHiRomSplitStrategy(new com.largomodo.floppyconvert.snes.SnesInterleaver());

    @TempDir
    Path tempDir;

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 4, 6, 8, 12, 16, 20, 24, 32})
    void chunkSequenceMatchesLookupTable(int sizeMbit) throws IOException {
        byte[] data = new byte[sizeMbit * SnesConstants.MBIT];
        SnesRom rom = new SnesRom(data, RomType.HiROM, 0, "TEST ROM", 0, 0, 0, 0x0001, 0xFFFE);

        List<byte[]> capturedFlags = new ArrayList<>();
        HeaderGenerator headerGen = (r, partSize, idx, isLast, flag) -> {
            capturedFlags.add(new byte[]{flag});
            return new byte[512];
        };

        List<File> parts = strategy.split(new SplitImage(rom, data, headerGen, data.length), tempDir, "test",
                (wd, bn, idx, total, r) -> wd.resolve(bn + "." + (idx + 1) + "gm").toFile());

        List<UfoHiRomChunker.UfoChunk> expectedChunks = UfoHiRomChunker.computeChunks(sizeMbit);
        assertEquals(expectedChunks.size(), parts.size(),
                "Part count must match lookup table for " + sizeMbit + " Mbit");

        for (int i = 0; i < expectedChunks.size(); i++) {
            assertEquals(expectedChunks.get(i).flag(), capturedFlags.get(i)[0],
                    "Chunk flag must match lookup table at index " + i + " for " + sizeMbit + " Mbit");
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 4, 6, 12, 20, 28, 32})
    void lastPartFlagIs0x00(int sizeMbit) throws IOException {
        byte[] data = new byte[sizeMbit * SnesConstants.MBIT];
        SnesRom rom = new SnesRom(data, RomType.HiROM, 0, "TEST ROM", 0, 0, 0, 0x0001, 0xFFFE);
        List<byte[]> capturedFlags = new ArrayList<>();
        HeaderGenerator headerGen = (r, partSize, idx, isLast, flag) -> {
            capturedFlags.add(new byte[]{flag});
            return new byte[512];
        };

        strategy.split(new SplitImage(rom, data, headerGen, data.length), tempDir, "test",
                (wd, bn, idx, total, r) -> wd.resolve(bn + "." + (idx + 1) + "gm").toFile());

        assertEquals((byte) 0x00, capturedFlags.getLast()[0],
                "Last part flag must be 0x00 for multi-chunk size " + sizeMbit + " Mbit");
    }

    @Test
    void chunkBytesMatchInputDataForKnownPattern() throws IOException {
        // Byte-level verification: data at each chunk offset matches the source array
        int sizeMbit = 4;
        byte[] data = new byte[sizeMbit * SnesConstants.MBIT];
        for (int i = 0; i < data.length; i++) {
            data[i] = (byte) (i & 0xFF);
        }
        SnesRom rom = new SnesRom(data, RomType.HiROM, 0, "TEST ROM", 0, 0, 0, 0x0001, 0xFFFE);
        // No header so chunk files contain only raw data bytes
        HeaderGenerator headerGen = (r, partSize, idx, isLast, flag) -> new byte[0];

        List<File> parts = strategy.split(new SplitImage(rom, data, headerGen, data.length), tempDir, "test",
                (wd, bn, idx, total, r) -> wd.resolve(bn + "." + (idx + 1) + "gm").toFile());

        int offset = 0;
        for (File part : parts) {
            byte[] chunk = Files.readAllBytes(part.toPath());
            for (int b = 0; b < chunk.length; b++) {
                assertEquals(data[offset + b], chunk[b], "Chunk byte at offset " + (offset + b) + " mismatch");
            }
            offset += chunk.length;
        }
        assertEquals(data.length, offset, "Total bytes written must equal input data length");
    }

    @Test
    void thirtyTwoMbitIsAccepted() {
        assertDoesNotThrow(() -> prepare(hiRom(32 * SnesConstants.MBIT)));
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
            "4194305, 33",     // one byte over 32 Mbit: the size is rounded up, not shown as 32
            "4325376, 33",
            "8388608, 64",
    })
    void aboveThirtyTwoMbitIsRefused(int sizeBytes, int shownMbit) {
        var e = assertThrows(com.largomodo.floppyconvert.snes.UnsupportedHardwareException.class,
                () -> prepare(hiRom(sizeBytes)));

        assertEquals("UFO hardware does not support HiROM > 32Mbit: ROM is " + shownMbit + " Mbit", e.getMessage());
    }

    @Test
    void theImageIsPaddedAndInterleaved() {
        // 10 Mbit whose every 32 KB block holds its own number
        byte[] data = new byte[10 * SnesConstants.MBIT];
        for (int i = 0; i < data.length; i++) {
            data[i] = (byte) (i / 0x8000);
        }
        SnesRom rom = new SnesRom(data, RomType.HiROM, 0, "TEST ROM", 0, 0, 0, 0x0001, 0xFFFE);

        byte[] image = prepare(rom).data();

        assertEquals(12 * SnesConstants.MBIT, image.length);
        assertEquals(1, image[0], "the first half starts with the upper 32 KB of the first 64 KB block");
        assertEquals(0, image[6 * SnesConstants.MBIT], "the second half starts with the lower 32 KB");
    }

    private static SnesRom hiRom(int sizeBytes) {
        return new SnesRom(new byte[sizeBytes], RomType.HiROM, 0, "TEST ROM", 0, 0, 0, 0x0001, 0xFFFE);
    }

    private SplitImage prepare(SnesRom rom) {
        return strategy.prepare(rom, null, NO_HEADERS);
    }

    private static final HeaderGenerator NO_HEADERS = (r, partSize, idx, isLast, flag) -> new byte[0];
}
