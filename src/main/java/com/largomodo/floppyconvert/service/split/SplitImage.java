package com.largomodo.floppyconvert.service.split;

import com.largomodo.floppyconvert.snes.SnesRom;
import com.largomodo.floppyconvert.snes.header.HeaderGenerator;

/**
 * What a {@link SplitStrategy} cuts: the ROM it accepted, the image built from it and where the part headers
 * come from. Only code in this package can make one, and the strategies make theirs in {@code prepare}, after
 * their checks.
 */
public final class SplitImage {

    private final SnesRom rom;
    private final byte[] data;
    private final HeaderGenerator headers;
    private final int sizeForName;

    SplitImage(SnesRom rom, byte[] data, HeaderGenerator headers, int sizeForName) {
        this.rom = rom;
        this.data = data;
        this.headers = headers;
        this.sizeForName = sizeForName;
    }

    SnesRom rom() {
        return rom;
    }

    byte[] data() {
        return data;
    }

    HeaderGenerator headers() {
        return headers;
    }

    /**
     * @return the size in bytes a Game Doctor part name shows. Only Game Doctor names use it; the other paths
     *         set it to the size of their image.
     */
    public int sizeForName() {
        return sizeForName;
    }
}
