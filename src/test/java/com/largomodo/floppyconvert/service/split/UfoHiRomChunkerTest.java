package com.largomodo.floppyconvert.service.split;

import com.largomodo.floppyconvert.service.split.UfoHiRomChunker.UfoChunk;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UfoHiRomChunkerTest {

    // Expected parts are worked out from ucon64 snes_split_ufo (snes.c 2558-2622): size_to_partsizes for 2, 4,
    // 12 and 20 Mbit, 4 Mbit parts plus the surplus for any other size; size_to_flags for 2, 4, 8, 12, 16, 20
    // and 24 Mbit, its 32 Mbit row for any other size; the last part always 00. Written as size:flag.
    @ParameterizedTest(name = "{0} Mbit -> {1}")
    @CsvSource({
            // sizes with a part list of their own
            " 2, 1:10 1:00",
            " 4, 2:10 2:00",
            "12, 4:40 2:10 4:10 2:00",
            "20, 4:40 4:40 2:10 4:10 4:10 2:00",
            // 4 Mbit parts with flags of their own
            " 8, 4:10 4:00",
            "16, 4:40 4:10 4:10 4:00",
            "24, 4:40 4:40 4:10 4:10 4:10 4:00",
            // 4 Mbit parts with the flags of the 32 Mbit row
            "28, 4:40 4:40 4:40 4:10 4:10 4:10 4:00",
            "32, 4:40 4:40 4:40 4:10 4:10 4:10 4:10 4:00",
            // sizes that leave a surplus: it is the last part
            " 1, 1:00",
            " 3, 3:00",
            " 5, 4:40 1:00",
            " 6, 4:40 2:00",
            " 9, 4:40 4:40 1:00",
            "13, 4:40 4:40 4:40 1:00",
            "18, 4:40 4:40 4:40 4:10 2:00",
            "31, 4:40 4:40 4:40 4:10 4:10 4:10 4:10 3:00",
    })
    void partsAndFlagsAreUcon64s(int sizeMbit, String expected) {
        String actual = UfoHiRomChunker.computeChunks(sizeMbit).stream()
                .map(chunk -> String.format("%d:%02X", chunk.sizeMbit(), chunk.flag()))
                .collect(Collectors.joining(" "));

        assertEquals(expected, actual);
        assertEquals(sizeMbit, UfoHiRomChunker.computeChunks(sizeMbit).stream().mapToInt(UfoChunk::sizeMbit).sum());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 33, 48})
    void sizesOutsideOneTo32MbitAreRefused(int sizeMbit) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> UfoHiRomChunker.computeChunks(sizeMbit));

        assertEquals("UFO hardware does not support HiROM size: " + sizeMbit + " Mbit", e.getMessage());
    }
}
