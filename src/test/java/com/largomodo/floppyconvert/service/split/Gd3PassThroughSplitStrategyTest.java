package com.largomodo.floppyconvert.service.split;

import com.largomodo.floppyconvert.snes.RomType;
import com.largomodo.floppyconvert.snes.SnesConstants;
import com.largomodo.floppyconvert.snes.SnesInterleaver;
import com.largomodo.floppyconvert.snes.SnesRom;
import com.largomodo.floppyconvert.snes.UnsupportedHardwareException;
import com.largomodo.floppyconvert.snes.header.HeaderGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Gd3PassThroughSplitStrategyTest {

    private static final HeaderGenerator FORMAT_HEADERS = (rom, partSize, index, isLast, flag) -> {
        throw new AssertionError("the file's own header is used, not the format's");
    };

    private final Gd3PassThroughSplitStrategy strategy = new Gd3PassThroughSplitStrategy(new SnesInterleaver());

    @TempDir
    Path tempDir;

    @Test
    void theFileIsCutAsItIsWithItsOwnHeaderOnPartA() throws IOException {
        int bodySize = 12 * SnesConstants.MBIT;
        byte[] file = new byte[512 + bodySize];
        for (int i = 0; i < file.length; i++) {
            file[i] = (byte) (i * 31 + i / 0x8000);
        }
        Path source = Files.write(tempDir.resolve("SF12GAM"), file);
        // The ROM the reader reports is linear and has other bytes than the file: none of them may be written
        SnesRom rom = new SnesRom(new byte[bodySize], RomType.LoROM, 0, "TEST ROM", 0, 0, 0, 0x0001, 0xFFFE,
                0, false, true);

        SplitImage image = strategy.prepare(rom, source.toFile(), FORMAT_HEADERS);
        List<File> parts = strategy.split(image, tempDir, "x",
                (dir, base, index, total, r) -> dir.resolve("part" + index).toFile());

        assertEquals(bodySize, image.sizeForName(), "the name shows the size of the file's body");
        assertEquals(2, parts.size());
        assertArrayEquals(Arrays.copyOfRange(file, 0, 512 + 8 * SnesConstants.MBIT),
                Files.readAllBytes(parts.get(0).toPath()), "part A: the file's header and first 8 Mbit");
        assertArrayEquals(Arrays.copyOfRange(file, 512 + 8 * SnesConstants.MBIT, file.length),
                Files.readAllBytes(parts.get(1).toPath()), "part B: the rest, without a header");
    }

    @Test
    // A Game Doctor file is still checked against what a Game Doctor can take.
    void aRomTheGameDoctorCannotTakeIsRefusedBeforeTheFileIsRead() {
        SnesRom tooLarge = new SnesRom(new byte[33 * SnesConstants.MBIT], RomType.HiROM, 0, "TEST ROM", 0, 0, 0,
                0x0001, 0xFFFE, 0, true, true);
        File missing = tempDir.resolve("missing").toFile();

        assertThrows(UnsupportedHardwareException.class, () -> strategy.prepare(tooLarge, missing, FORMAT_HEADERS));
    }
}
