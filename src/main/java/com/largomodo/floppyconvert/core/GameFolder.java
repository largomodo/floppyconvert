package com.largomodo.floppyconvert.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The output folder of one game in batch mode. After a conversion it holds the disks of that conversion:
 * the new images are moved in, then images an earlier conversion left there are removed.
 * <p>
 * Both steps run under a lock per folder, so two ROMs with one base name that are converted at the same
 * time leave the complete set of whichever came last, not a mix. The lock covers this process only.
 */
final class GameFolder {

    private static final Logger log = LoggerFactory.getLogger(GameFolder.class);

    // A fixed number of locks, shared by folders with the same hash: enough to keep two writers of one
    // folder apart without keeping an entry per game
    private static final Object[] LOCKS = new Object[64];

    static {
        for (int i = 0; i < LOCKS.length; i++) {
            LOCKS[i] = new Object();
        }
    }

    @FunctionalInterface
    interface Mover {
        void move(Path image, Path folder) throws IOException;
    }

    private GameFolder() {
    }

    /**
     * @param folder        the game's folder; it exists
     * @param imageBaseName the name the game's images start with (RomProcessor.createDiskName)
     * @param images        the new set, in a workspace
     * @param mover         moves one image into the folder under its own file name
     * @throws IOException if an image cannot be moved, in which case nothing is removed, or if an image of an
     *                     earlier conversion cannot be removed
     */
    static void replaceSet(Path folder, String imageBaseName, List<Path> images, Mover mover) throws IOException {
        synchronized (lockFor(folder)) {
            Set<String> written = new HashSet<>();
            for (Path image : images) {
                mover.move(image, folder);
                written.add(image.getFileName().toString());
            }
            removeOtherImages(folder, imageBaseName, written);
        }
    }

    // Only names createDiskName writes are touched: base.img and base_<n>.img, n from 1 without leading zeros
    private static void removeOtherImages(Path folder, String imageBaseName, Set<String> written) throws IOException {
        Pattern imageName = Pattern.compile(Pattern.quote(imageBaseName) + "(_[1-9]\\d*)?\\.img");
        List<Path> stale;
        try (Stream<Path> files = Files.list(folder)) {
            stale = files.filter(Files::isRegularFile)
                    .filter(file -> imageName.matcher(file.getFileName().toString()).matches())
                    .filter(file -> !written.contains(file.getFileName().toString()))
                    .sorted()
                    .toList();
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
        // Every image is tried, so that one that cannot be removed does not keep the others
        IOException failure = null;
        List<String> failed = new ArrayList<>();
        for (Path file : stale) {
            try {
                if (Files.deleteIfExists(file)) {
                    log.warn("Removed image of an earlier conversion: {}", file);
                }
            } catch (IOException e) {
                failed.add(file.getFileName() + " (" + BatchRunner.describe(e) + ")");
                if (failure == null) {
                    failure = e;
                }
            }
        }
        if (failure != null) {
            IOException summary = new IOException("The new images are in place, but images of an earlier conversion"
                    + " cannot be removed from " + folder + ": " + String.join(", ", failed));
            summary.addSuppressed(failure);
            throw summary;
        }
    }

    // The real path, so that two spellings of one folder (a link in the output tree) share a lock
    private static Object lockFor(Path folder) throws IOException {
        return LOCKS[Math.floorMod(folder.toRealPath().hashCode(), LOCKS.length)];
    }
}
