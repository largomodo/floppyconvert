package com.largomodo.floppyconvert.format;

import java.io.File;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * SNES backup unit formats this tool can produce floppy sets for.
 */
public enum CopierFormat {
    FIG,   // Pro Fighter Q/X/Turbo
    SWC,   // Super Wild Card
    UFO,   // Super UFO
    GD3;   // Game Doctor SF3/SF6/SF7

    // Returns Optional to signal graceful fallback for .sfc (no matching format)
    public static Optional<CopierFormat> fromFileExtension(String extension) {
        if (extension == null || extension.isEmpty()) {
            return Optional.empty();
        }

        // Case-insensitive matching: filesystem case sensitivity varies
        String normalized = extension.startsWith(".") ? extension.substring(1) : extension;
        normalized = normalized.toLowerCase();

        return switch (normalized) {
            case "fig" -> Optional.of(FIG);
            case "swc" -> Optional.of(SWC);
            case "ufo" -> Optional.of(UFO);
            default -> Optional.empty();  // .sfc, .078, unrecognized fall through
        };
    }

    public String getFileExtension() {
        return switch (this) {
            case FIG -> "fig";
            case SWC -> "swc";
            case UFO -> "ufo";
            case GD3 -> "078";
        };
    }

    public Predicate<File> getSplitPartFilter() {
        return switch (this) {
            // FIG and SWC share identical numeric-extension naming; combined case arm (ref: DL-004)
            case FIG, SWC -> file -> {
                String name = file.getName();
                return name.matches(".*\\.[0-9]+$");
            };
            case UFO -> file -> {
                String name = file.getName();
                return name.matches(".*\\.[0-9]+gm$");
            };
            // The names NativeRomSplitter.gd3PartName produces: SF + size digits + letters and digits, 6 to 8
            // characters in all (a second size digit is one of the 3 to 5 after the first). Split output is
            // collected by name, so the filter must accept every such name; the SF + digit prefix rejects
            // unrelated .078 files.
            case GD3 -> file -> file.getName().matches("(?i)SF\\d[A-Z0-9]{3,5}\\.078");
        };
    }
}
