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
 * {@link #split} takes only a {@link SplitImage}, and only {@link #prepare} makes one. Part names come from
 * NativeRomSplitter via FilenameProvider. No snes or format class imports service.split.
 */
public interface SplitStrategy {

    /**
     * Checks the ROM and builds the image to cut.
     *
     * @param source        the file the ROM was read from, for a path that cuts the file itself
     * @param formatHeaders the header generator of the target format
     * @throws UnsupportedHardwareException if this path cannot convert the ROM
     */
    SplitImage prepare(SnesRom rom, File source, HeaderGenerator formatHeaders) throws IOException;

    /**
     * @param filenameProvider names the part files
     */
    List<File> split(SplitImage image, Path workDir, String baseName, FilenameProvider filenameProvider)
            throws IOException;
}
