package com.largomodo.floppyconvert.service.split;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Part sizes and multi-file flags of a split Super UFO HiROM image.
 * <p>
 * Port of the HiROM branch of ucon64 {@code snes_split_ufo} (snes.c 2558-2622). The copier loads the parts
 * into fixed banks, so four image sizes have a part list of their own and every other size is cut in 4 Mbit
 * parts plus what is left. The flags come from a second table with its own sizes: 0x40 and 0x10 mark a part
 * that is followed by another one, 0x00 the last part.
 */
public class UfoHiRomChunker {

    private static final Map<Integer, int[]> PART_SIZES_MBIT = Map.of(
            2, new int[]{1, 1},
            4, new int[]{2, 2},
            12, new int[]{4, 2, 4, 2},
            20, new int[]{4, 4, 2, 4, 4, 2});

    private static final Map<Integer, int[]> FLAGS = Map.of(
            2, new int[]{0x10, 0},
            4, new int[]{0x10, 0},
            8, new int[]{0x10, 0},
            12, new int[]{0x40, 0x10, 0x10, 0},
            16, new int[]{0x40, 0x10, 0x10, 0},
            20, new int[]{0x40, 0x40, 0x10, 0x10, 0x10, 0},
            24, new int[]{0x40, 0x40, 0x10, 0x10, 0x10, 0});

    // The 32 Mbit row, which ucon64 also uses for every size the table does not name
    private static final int[] DEFAULT_FLAGS = {0x40, 0x40, 0x40, 0x10, 0x10, 0x10, 0x10, 0};

    private static final int MAX_SIZE_MBIT = 32;

    /**
     * @param totalSizeMbit size of the padded image in Mbit, 1 to 32 (see SnesInterleaver.ufoHiRomSize)
     * @return the parts in order, with their sizes and multi-file flags
     */
    public static List<UfoChunk> computeChunks(int totalSizeMbit) {
        if (totalSizeMbit <= 0 || totalSizeMbit > MAX_SIZE_MBIT) {
            throw new IllegalArgumentException("UFO hardware does not support HiROM size: " + totalSizeMbit + " Mbit");
        }

        int[] partSizes = PART_SIZES_MBIT.get(totalSizeMbit);
        int surplus = 0;
        if (partSizes == null) {
            partSizes = new int[totalSizeMbit / 4];
            Arrays.fill(partSizes, 4);
            surplus = totalSizeMbit % 4;
        }
        int[] flags = FLAGS.getOrDefault(totalSizeMbit, DEFAULT_FLAGS);

        List<UfoChunk> chunks = new ArrayList<>();
        for (int i = 0; i < partSizes.length; i++) {
            boolean last = surplus == 0 && i == partSizes.length - 1;
            chunks.add(new UfoChunk(partSizes[i], (byte) (last ? 0 : flags[i])));
        }
        if (surplus > 0) {
            chunks.add(new UfoChunk(surplus, (byte) 0));
        }
        return chunks;
    }

    /**
     * Chunk specification: size in Mbit and multi-file flag byte.
     */
    public record UfoChunk(int sizeMbit, byte flag) {
        public UfoChunk {
            if (sizeMbit <= 0) {
                throw new IllegalArgumentException("Chunk size must be positive");
            }
        }
    }
}
