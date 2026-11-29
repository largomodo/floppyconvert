// Exhaustive (CopierFormat, RomType) matrix verifying strategy class selection.
package com.largomodo.floppyconvert.service.split;

import com.largomodo.floppyconvert.format.CopierFormat;
import com.largomodo.floppyconvert.snes.RomType;
import com.largomodo.floppyconvert.snes.SnesRom;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SplitStrategyFactoryTest {

    private final SplitStrategyFactory factory = new SplitStrategyFactory(new com.largomodo.floppyconvert.snes.SnesInterleaver());

    @ParameterizedTest(name = "{0} {1} gameDoctorInput={2} -> {3}")
    @MethodSource("strategyMatrix")
    void strategySelectionMatchesFormatAndRom(CopierFormat format, RomType romType, boolean gameDoctorInput,
                                              Class<? extends SplitStrategy> expectedClass) {
        SnesRom rom = new SnesRom(new byte[0x10000], romType, 0, "TEST ROM", 0, 0, 0, 0x0001, 0xFFFE,
                0, false, gameDoctorInput);

        // Exactly this class: the pass-through strategy is a subclass of the Game Doctor strategy
        assertEquals(expectedClass, factory.get(format, rom).getClass());
    }

    static Stream<Arguments> strategyMatrix() {
        return Stream.of(
                // One Game Doctor strategy for both map types: its layout tells them apart
                Arguments.of(CopierFormat.GD3, RomType.HiROM, false, Gd3SplitStrategy.class),
                Arguments.of(CopierFormat.GD3, RomType.LoROM, false, Gd3SplitStrategy.class),
                // An input that already is a Game Doctor file is cut as it is, for GD3 output only
                Arguments.of(CopierFormat.GD3, RomType.HiROM, true, Gd3PassThroughSplitStrategy.class),
                Arguments.of(CopierFormat.GD3, RomType.LoROM, true, Gd3PassThroughSplitStrategy.class),
                Arguments.of(CopierFormat.UFO, RomType.HiROM, false, UfoHiRomSplitStrategy.class),
                Arguments.of(CopierFormat.UFO, RomType.LoROM, false, StandardSplitStrategy.class),
                Arguments.of(CopierFormat.UFO, RomType.HiROM, true, UfoHiRomSplitStrategy.class),
                Arguments.of(CopierFormat.UFO, RomType.LoROM, true, StandardSplitStrategy.class),
                Arguments.of(CopierFormat.FIG, RomType.LoROM, false, StandardSplitStrategy.class),
                Arguments.of(CopierFormat.FIG, RomType.HiROM, false, StandardSplitStrategy.class),
                Arguments.of(CopierFormat.FIG, RomType.HiROM, true, StandardSplitStrategy.class),
                Arguments.of(CopierFormat.SWC, RomType.LoROM, false, StandardSplitStrategy.class),
                Arguments.of(CopierFormat.SWC, RomType.HiROM, false, StandardSplitStrategy.class),
                Arguments.of(CopierFormat.SWC, RomType.LoROM, true, StandardSplitStrategy.class)
        );
    }
}
