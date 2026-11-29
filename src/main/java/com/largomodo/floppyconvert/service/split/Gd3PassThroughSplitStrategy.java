package com.largomodo.floppyconvert.service.split;

import com.largomodo.floppyconvert.snes.SnesInterleaver;
import com.largomodo.floppyconvert.snes.SnesRom;
import com.largomodo.floppyconvert.snes.header.HeaderGenerator;
import com.largomodo.floppyconvert.util.GameDoctorSet;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;

/**
 * The Game Doctor path for an input that already is a Game Doctor file: the file is cut as it is. Its own
 * 512-byte header goes on part A and its body is neither re-detected nor re-interleaved. This is what
 * {@code ucon64 -s} does, and it reproduces the hardware-verified disk sets.
 * <p>
 * The file is read again because SnesRom holds the linear body only. A split set is read as one file.
 */
public class Gd3PassThroughSplitStrategy extends Gd3SplitStrategy {

    private static final int HEADER_SIZE = 512;

    public Gd3PassThroughSplitStrategy(SnesInterleaver interleaver) {
        super(interleaver);
    }

    @Override
    public SplitImage prepare(SnesRom rom, File source, HeaderGenerator formatHeaders) throws IOException {
        validate(rom);
        byte[] file = GameDoctorSet.read(source.toPath());
        byte[] sourceHeader = Arrays.copyOf(file, HEADER_SIZE);
        byte[] body = Arrays.copyOfRange(file, HEADER_SIZE, file.length);
        HeaderGenerator sourceHeaders = (r, partSize, partIndex, isLastPart, chunkFlag) ->
                partIndex == 0 ? sourceHeader : new byte[0];
        return new SplitImage(rom, body, sourceHeaders, body.length);
    }
}
