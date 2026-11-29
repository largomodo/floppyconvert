package com.largomodo.floppyconvert.service.split;

import com.largomodo.floppyconvert.snes.SnesRom;
import com.largomodo.floppyconvert.snes.UnsupportedHardwareException;
import com.largomodo.floppyconvert.snes.header.HeaderGenerator;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * One way of turning a ROM into the parts of a copier format.
 * <p>
 * A strategy is a whole conversion path: what it refuses, the image it cuts and how it cuts it. Formats that
 * share a path share all three: FIG, SWC and UFO LoROM are one {@link StandardSplitStrategy}.
 * <p>
 * NativeRomSplitter calls {@link #validate}, {@link #prepare} and {@link #split} in that order. Part names
 * come from NativeRomSplitter via FilenameProvider. No snes or format class imports service.split.
 */
public interface SplitStrategy {

    /**
     * @throws UnsupportedHardwareException if this path cannot convert the ROM
     */
    void validate(SnesRom rom) throws UnsupportedHardwareException;

    /**
     * @return the image {@link #split} cuts: the ROM padded and interleaved as this path needs it, or as it is
     */
    byte[] prepare(SnesRom rom);

    /**
     * @param preparedData     the image of {@link #prepare}, or one the caller brings along (a Game Doctor file
     *                         that is split as it is)
     * @param filenameProvider lambda delegating filename construction to NativeRomSplitter.createFilename
     */
    List<File> split(SnesRom rom, byte[] preparedData, HeaderGenerator headerGen,
                     Path workDir, String baseName, FilenameProvider filenameProvider) throws IOException;
}
