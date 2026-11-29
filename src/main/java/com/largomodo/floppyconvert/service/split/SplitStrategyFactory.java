package com.largomodo.floppyconvert.service.split;

import com.largomodo.floppyconvert.format.CopierFormat;
import com.largomodo.floppyconvert.snes.RomType;
import com.largomodo.floppyconvert.snes.SnesInterleaver;

/**
 * Factory for per-format split strategies. (ref: DL-004, DL-005)
 * <p>
 * Mirrors HeaderGeneratorFactory: singleton instances wired once, selected by
 * (CopierFormat, RomType) switch. Placement in service.split preserves the dependency
 * direction (service depends on snes/format abstractions, not the reverse); this mirrors
 * the snes/header subpackage layout. (ref: DL-005)
 * One Gd3SplitStrategy serves HiROM and LoROM: its Gd3Layout tells them apart. (ref: DL-007)
 */
public class SplitStrategyFactory {

    private final StandardSplitStrategy standard;
    private final UfoHiRomSplitStrategy ufoHiRom;
    private final Gd3SplitStrategy gd3;

    /**
     * @param interleaver builds the images of the two paths that pad and interleave (GD3, UFO HiROM)
     */
    public SplitStrategyFactory(SnesInterleaver interleaver) {
        this.standard = new StandardSplitStrategy();
        this.ufoHiRom = new UfoHiRomSplitStrategy(interleaver);
        this.gd3 = new Gd3SplitStrategy(interleaver);
    }

    /**
     * Returns the strategy for the given (format, romType) combination.
     * GD3 + any type -> Gd3SplitStrategy.
     * UFO + HiROM (extended or not) -> UfoHiRomSplitStrategy.
     * Everything else (FIG, SWC, UFO LoROM) -> StandardSplitStrategy.
     */
    public SplitStrategy get(CopierFormat format, RomType romType) {
        return switch (format) {
            case GD3 -> gd3;
            case UFO -> romType == RomType.HiROM ? ufoHiRom : standard;
            case FIG, SWC -> standard;
        };
    }
}
