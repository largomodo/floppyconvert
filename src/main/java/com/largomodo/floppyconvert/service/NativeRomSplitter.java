package com.largomodo.floppyconvert.service;

import com.largomodo.floppyconvert.format.CopierFormat;
import com.largomodo.floppyconvert.service.split.FilenameProvider;
import com.largomodo.floppyconvert.service.split.SplitStrategy;
import com.largomodo.floppyconvert.service.split.SplitStrategyFactory;
import com.largomodo.floppyconvert.snes.Gd3Layout;
import com.largomodo.floppyconvert.snes.SnesConstants;
import com.largomodo.floppyconvert.snes.SnesRom;
import com.largomodo.floppyconvert.snes.SnesRomReader;
import com.largomodo.floppyconvert.snes.UnsupportedHardwareException;
import com.largomodo.floppyconvert.snes.header.HeaderGenerator;
import com.largomodo.floppyconvert.snes.header.HeaderGeneratorFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Native Java implementation of ROM splitting for SNES backup unit formats.
 * <p>
 * Processes SNES ROMs using pure Java logic:
 * <ul>
 *   <li>Direct ROM parsing using {@link SnesRomReader}</li>
 *   <li>Format-specific header generation via {@link HeaderGeneratorFactory}</li>
 *   <li>Split policy delegated to SplitStrategy implementations via {@link SplitStrategyFactory}</li>
 * </ul>
 * <p>
 * <b>Splitting Strategy:</b>
 * <ul>
 *   <li>Chunk sizes and interleaving are strategy-determined per format and ROM type</li>
 *   <li>File naming: .1, .2, .3... for standard; SF-code names with .078 suffix for GD3 (ucon64 naming)</li>
 * </ul>
 */
public class NativeRomSplitter implements RomSplitter {

    private static final Logger logger = LoggerFactory.getLogger(NativeRomSplitter.class);

    private static final int GD3_HEADER_SIZE = 512;

    /**
     * Input to the split strategy: the bytes to cut, the header source and, for GD3, the size the part names show.
     */
    private record Prepared(byte[] data, HeaderGenerator headerGen, int gd3NameBytes) {
    }

    private final SnesRomReader reader;
    private final HeaderGeneratorFactory headerFactory;
    private final SplitStrategyFactory strategyFactory;

    /**
     * Constructs a NativeRomSplitter with required dependencies.
     *
     * @param reader          ROM metadata reader
     * @param headerFactory   Factory for format-specific header generators
     * @param strategyFactory Factory for the conversion path of each format
     */
    public NativeRomSplitter(SnesRomReader reader, HeaderGeneratorFactory headerFactory,
                             SplitStrategyFactory strategyFactory) {
        this.reader = reader;
        this.headerFactory = headerFactory;
        this.strategyFactory = strategyFactory;
    }

    @Override
    public List<File> split(File inputRom, Path workDir, CopierFormat format) throws IOException {
        if (inputRom == null || !inputRom.exists()) {
            throw new IllegalArgumentException("Input ROM does not exist: " + inputRom);
        }
        if (workDir == null || !workDir.toFile().isDirectory()) {
            throw new IllegalArgumentException("Work directory is not a directory: " + workDir);
        }

        SnesRom rom = reader.load(inputRom.toPath(), format);

        // The strategy is the whole conversion path of the (format, ROM type) combination: what it refuses,
        // the image it cuts and how it cuts it. What is still decided here by format is the part names and
        // the Game Doctor input that is split as it is (see prepare). (ref: DL-004)
        // Dependency direction: NativeRomSplitter (service) depends on SplitStrategy (service.split)
        // which depends on snes/format abstractions. SplitStrategy impls must not import core/.
        SplitStrategy strategy = strategyFactory.get(format, rom.type());
        try {
            strategy.validate(rom);
        } catch (UnsupportedHardwareException e) {
            logger.error("Hardware validation failed: {}", e.getMessage());
            throw e;
        }

        String baseName = getBaseName(inputRom);
        Prepared prepared = prepare(inputRom, rom, format, strategy);

        FilenameProvider filenameProvider = format == CopierFormat.GD3
                ? gd3Filenames(inputRom.getName(), prepared.gd3NameBytes())
                : (wd, bn, partIndex, totalParts, r) -> createFilename(wd, bn, format, partIndex, totalParts);

        List<File> parts = strategy.split(rom, prepared.data(), prepared.headerGen(), workDir, baseName, filenameProvider);
        logger.debug("Split {} into {} parts [{}]", inputRom.getName(), parts.size(), format.name());
        return parts;
    }

    private Prepared prepare(File inputRom, SnesRom rom, CopierFormat format, SplitStrategy strategy)
            throws IOException {
        // Only GD3 output passes a Game Doctor input through; other formats treat it as a headered ROM.
        if (format == CopierFormat.GD3 && rom.gd3Headered()) {
            return passThroughGd3(inputRom);
        }
        int gd3NameBytes = format == CopierFormat.GD3 ? Gd3Layout.of(rom).sizeMbitForName() * SnesConstants.MBIT : 0;
        return new Prepared(strategy.prepare(rom), headerFactory.get(format), gd3NameBytes);
    }

    /**
     * An input that already is a Game Doctor file is split as it is: its own 512-byte header goes on part A and its
     * body is cut without re-detection or re-interleaving. This is what {@code ucon64 -s} does, and it reproduces
     * the hardware-verified disk sets. The file is read again because SnesRom holds the linear body only; carrying
     * the 512 header bytes in it would break the invariant that {@code rawData} is linear.
     */
    private Prepared passThroughGd3(File inputRom) throws IOException {
        byte[] file = Files.readAllBytes(inputRom.toPath());
        byte[] sourceHeader = Arrays.copyOf(file, GD3_HEADER_SIZE);
        byte[] body = Arrays.copyOfRange(file, GD3_HEADER_SIZE, file.length);
        HeaderGenerator sourceHeaderGen = (rom, partSize, partIndex, isLastPart, chunkFlag) ->
                partIndex == 0 ? sourceHeader : new byte[0];
        return new Prepared(body, sourceHeaderGen, body.length);
    }

    /**
     * Creates a filename for a split part of a non-GD3 format.
     * <ul>
     *   <li>FIG/SWC: baseName.1, baseName.2, ...</li>
     *   <li>UFO: baseName.1gm, baseName.2gm, ...</li>
     * </ul>
     * GD3 names depend on the full source file name and the image size; see {@link #gd3Filenames}.
     */
    private File createFilename(Path workDir, String baseName, CopierFormat format, int partIndex, int totalParts) {
        String filename = switch (format) {
            case FIG, SWC -> baseName + "." + (partIndex + 1);
            case UFO -> baseName + "." + (partIndex + 1) + "gm";
            case GD3 -> throw new IllegalArgumentException("GD3 part names come from gd3Filenames");
        };
        return workDir.resolve(filename).toFile();
    }

    /**
     * Part names for GD3, after ucon64 {@code gd_make_name} (snes.c 1471) and the naming half of
     * {@code snes_gd_make_names} (snes.c 2401): "SF" + size in Mbit + 3 characters of the file name + part letter.
     * <p>
     * A name holds letters and digits only. ucon64 lets '-' through and writes '_' for a space, a dot and a
     * missing character, but the 8.3 name on the floppy keeps letters and digits only, so such a part would
     * get another name on the disk than in the split, and the X of a ROM below 10 Mbit would leave index 6.
     * Characters that are not letters or digits are therefore skipped, and a missing character is an X.
     * For a file name that starts with 3 letters or digits the names are ucon64's, except for a LoROM below
     * 10 Mbit in several parts, which ucon64 does not name usably (see gd3PartName).
     *
     * @param sourceFileName full input file name including its extension
     * @param sizeBytes      size of the image being split; its Mbit count is the size digits of the name
     */
    private static FilenameProvider gd3Filenames(String sourceFileName, int sizeBytes) {
        return (workDir, baseName, partIndex, totalParts, rom) ->
                workDir.resolve(gd3PartName(sourceFileName, sizeBytes, partIndex, totalParts) + ".078").toFile();
    }

    // Package-private so the naming rules are testable without a split.
    static String gd3PartName(String sourceFileName, int sizeBytes, int partIndex, int totalParts) {
        boolean below10Mbit = sizeBytes < 10 * SnesConstants.MBIT;
        int stemLength = below10Mbit ? 6 : 7;

        // The letters and digits of the file name without its extension
        int lastDot = sourceFileName.lastIndexOf('.');
        String source = (lastDot > 0 ? sourceFileName.substring(0, lastDot) : sourceFileName)
                .replaceAll("[^A-Za-z0-9]", "");

        // "sf" + size digits + first 3 characters of the source, X where the source has none
        String name = cut("sf" + (sizeBytes / SnesConstants.MBIT) + cut(source, 3) + "XXX", stemLength);
        // A source already named sf<size>... keeps its own name (this is how ucon64 re-splits its own output)
        if (startsWithIgnoreCase(name, source, below10Mbit ? 3 : 4)) {
            name = cut(source + "XXX", stemLength);
        }

        String upper = name.toUpperCase(Locale.ROOT);
        if (totalParts == 1) {
            return upper;
        }

        // Below 10 Mbit the 6-character stem is padded with X before the part letter. For a HiROM this is ucon64's
        // name (the firmware checks for the X). For a LoROM in several parts (above 8 and below 10 Mbit) ucon64
        // writes the letter past the end of the string, so both parts would get one name and the second would
        // overwrite the first. The X for such a LoROM is our choice and is not verified on hardware.
        String separator = below10Mbit ? "X" : "";
        return upper + separator + (char) ('A' + partIndex);
    }

    private static String cut(String s, int maxLength) {
        return s.length() > maxLength ? s.substring(0, maxLength) : s;
    }

    // name is never shorter than count, so a shorter source cannot match (as with ucon64's strnicmp)
    private static boolean startsWithIgnoreCase(String name, String source, int count) {
        return source.length() >= count && name.regionMatches(true, 0, source, 0, count);
    }

    /**
     * Extracts the base filename (without extension) from a ROM file.
     */
    private String getBaseName(File file) {
        String name = file.getName();
        int lastDot = name.lastIndexOf('.');
        return (lastDot > 0) ? name.substring(0, lastDot) : name;
    }
}
