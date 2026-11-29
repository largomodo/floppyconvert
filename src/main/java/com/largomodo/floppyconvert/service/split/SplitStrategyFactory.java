package com.largomodo.floppyconvert.service.split;

import com.largomodo.floppyconvert.format.CopierFormat;
import com.largomodo.floppyconvert.snes.SnesRom;
import com.largomodo.floppyconvert.snes.SnesInterleaver;

/**
 * Factory for per-format split strategies.
 * <p>
 * Singleton instances wired once, selected by target format and ROM.
 * One Gd3SplitStrategy serves HiROM and LoROM: its Gd3Layout tells them apart.
 */
public class SplitStrategyFactory {

    private final StandardSplitStrategy standard;
    private final UfoHiRomSplitStrategy ufoHiRom;
    private final Gd3SplitStrategy gd3;
    private final Gd3PassThroughSplitStrategy gd3PassThrough;

    /**
     * @param interleaver builds the images of the paths that pad and interleave (GD3, UFO HiROM)
     */
    public SplitStrategyFactory(SnesInterleaver interleaver) {
        this.standard = new StandardSplitStrategy();
        this.ufoHiRom = new UfoHiRomSplitStrategy(interleaver);
        this.gd3 = new Gd3SplitStrategy(interleaver);
        this.gd3PassThrough = new Gd3PassThroughSplitStrategy(interleaver);
    }

    /**
     * Returns the strategy for a ROM and a target format.
     * GD3 + input that is a Game Doctor file -> Gd3PassThroughSplitStrategy.
     * GD3 + any other input -> Gd3SplitStrategy.
     * UFO + HiROM -> UfoHiRomSplitStrategy.
     * Everything else (FIG, SWC, UFO LoROM) -> StandardSplitStrategy.
     */
    public SplitStrategy get(CopierFormat format, SnesRom rom) {
        return switch (format) {
            case GD3 -> rom.gd3Headered() ? gd3PassThrough : gd3;
            case UFO -> rom.isHiRom() ? ufoHiRom : standard;
            case FIG, SWC -> standard;
        };
    }
}
