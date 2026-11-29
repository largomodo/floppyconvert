package com.largomodo.floppyconvert.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * A Game Doctor file that was split for floppies: SF16GAMA.078, SF16GAMB.078, ...
 * <p>
 * The first part starts with the Game Doctor header, the others are the rest of the file cut into pieces, so
 * the parts read one after the other are the unsplit file. A set is recognised by its first part: a file with
 * a Game Doctor name ending in A, that starts with the header, holds less than its name says, and has a
 * neighbour of the same name ending in B without a header. The name alone does not tell: SF16GAMA can be a
 * whole file.
 * <p>
 * A Game Doctor names a file SF + its size in Mbit + a short id, and ucon64 does the same. That number is what
 * tells a whole file from a first part, and a complete set from one with a part missing.
 */
public final class GameDoctorSet {

    private static final byte[] MAGIC = "GAME DOCTOR SF 3".getBytes(StandardCharsets.US_ASCII);
    private static final int HEADER_SIZE = 512;
    private static final int MBIT = 131072;
    private static final Pattern SIZE_DIGITS = Pattern.compile("(?i)^sf(\\d{1,2})");

    private GameDoctorSet() {
    }

    /**
     * @return the parts of the set that starts with file, in order and with file first; empty when file is not
     *         the first part of a split set
     */
    public static List<Path> partsStartingWith(Path file) throws IOException {
        PartName name = PartName.of(file);
        if (name == null || name.letter != 'A' || !startsWithHeader(file)) {
            return List.of();
        }
        // Only a file named by its size can be told from a whole file, and checked for a missing part
        List<Integer> sizes = sizesTheNameAllows(file);
        if (sizes.isEmpty() || sizes.contains(mbitOf(Files.size(file) - HEADER_SIZE))) {
            return List.of();
        }
        List<Path> parts = new ArrayList<>();
        parts.add(file);
        for (char letter = 'B'; letter <= 'Z'; letter++) {
            Path next = name.sibling(letter);
            if (next == null || startsWithHeaderIfReadable(next)) {
                break;
            }
            parts.add(next);
        }
        return parts.size() > 1 ? parts : List.of();
    }

    /**
     * @return whether file is the second or a later part of a split set whose first part is there too. Such a
     *         file is not a ROM of its own: it is read together with the first part.
     */
    public static boolean isLaterPart(Path file) {
        return firstPartOf(file) != null;
    }

    /**
     * @return the first part of the set file is a later part of, or null when it is not one
     */
    public static Path firstPartOf(Path file) {
        try {
            PartName name = PartName.of(file);
            if (name == null || name.letter == 'A' || startsWithHeaderIfReadable(file)) {
                return null;
            }
            Path first = name.sibling('A');
            if (first == null) {
                return null;
            }
            for (Path part : partsStartingWith(first)) {
                if (Files.isSameFile(part, file)) {
                    return first;
                }
            }
            return null;
        } catch (IOException e) {
            // Not readable as a part of a set: let it be read as a file of its own, which reports the problem
            return null;
        }
    }

    /**
     * @return the bytes of the unsplit file when file is the first part of a split set, the bytes of file
     *         otherwise
     * @throws SizeMismatchException when a file with a Game Doctor name and header does not hold the Mbit its
     *                               name says: a part of its set is missing, or it is a part given alone
     */
    public static byte[] read(Path file) throws IOException {
        List<Path> parts = partsStartingWith(file);
        byte[] bytes;
        if (parts.isEmpty()) {
            bytes = Files.readAllBytes(file);
        } else {
            ByteArrayOutputStream joined = new ByteArrayOutputStream();
            for (Path part : parts) {
                joined.write(Files.readAllBytes(part));
            }
            bytes = joined.toByteArray();
        }
        if (startsWithMagic(bytes)) {
            requireTheSizeItsNameSays(file, parts.isEmpty() ? List.of(file) : parts, bytes.length - HEADER_SIZE);
        }
        return bytes;
    }

    /**
     * A Game Doctor file or set that does not hold the number of Mbit its name says.
     */
    public static final class SizeMismatchException extends IOException {
        SizeMismatchException(String message) {
            super(message);
        }
    }

    private static void requireTheSizeItsNameSays(Path file, List<Path> parts, long bodyLength) throws IOException {
        List<Integer> sizes = sizesTheNameAllows(file);
        int mbit = mbitOf(bodyLength);
        if (sizes.isEmpty() || sizes.contains(mbit)) {
            return;
        }
        String found = parts.stream().map(part -> part.getFileName().toString()).collect(Collectors.joining(", "));
        throw new SizeMismatchException("The name says " + sizes.getFirst() + " Mbit, but " + found
                + (parts.size() == 1 ? " holds " : " hold ") + mbit
                + " Mbit: a part of the Game Doctor set is missing, or the file is misnamed");
    }

    // The sizes a Game Doctor name stands for; none for any other name. SF82ABC can be 8 Mbit of "2AB" or
    // 82 Mbit of "ABC", so both count; ucon64 rounds the size down to whole Mbit, as does mbitOf.
    private static List<Integer> sizesTheNameAllows(Path file) {
        String fileName = file.getFileName().toString();
        Matcher digits = SIZE_DIGITS.matcher(fileName);
        if (!SnesRomMatcher.isGameDoctorName(fileName) || !digits.find()) {
            return List.of();
        }
        int both = Integer.parseInt(digits.group(1));
        int first = Integer.parseInt(digits.group(1).substring(0, 1));
        return both == first ? List.of(both) : List.of(both, first);
    }

    private static int mbitOf(long bodyLength) {
        return (int) (bodyLength / MBIT);
    }

    private static boolean startsWithMagic(byte[] bytes) {
        return bytes.length >= MAGIC.length && Arrays.equals(bytes, 0, MAGIC.length, MAGIC, 0, MAGIC.length);
    }

    // A part that cannot be read still is a part: reading the set from its first part reports it, once
    private static boolean startsWithHeaderIfReadable(Path file) {
        try {
            return startsWithHeader(file);
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean startsWithHeader(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            return Arrays.equals(in.readNBytes(MAGIC.length), MAGIC);
        }
    }

    /**
     * A file name taken apart as stem + part letter + extension: SF16GAM, A, .078.
     */
    private record PartName(Path directory, String stem, char letter, boolean lowerCase, String extension) {

        static PartName of(Path file) {
            String fileName = file.getFileName().toString();
            int dot = fileName.lastIndexOf('.');
            String base = dot > 0 ? fileName.substring(0, dot) : fileName;
            String extension = dot > 0 ? fileName.substring(dot) : "";
            if (base.length() < 2) {
                return null;
            }
            char last = base.charAt(base.length() - 1);
            char letter = Character.toUpperCase(last);
            if (letter < 'A' || letter > 'Z') {
                return null;
            }
            Path directory = file.toAbsolutePath().getParent();
            return new PartName(directory, base.substring(0, base.length() - 1), letter, Character.isLowerCase(last),
                    extension);
        }

        // The neighbour with another part letter, in the case of this name's letter or else in the other case
        Path sibling(char upperCaseLetter) {
            char sameCase = lowerCase ? Character.toLowerCase(upperCaseLetter) : upperCaseLetter;
            char otherCase = lowerCase ? upperCaseLetter : Character.toLowerCase(upperCaseLetter);
            for (char letter : new char[]{sameCase, otherCase}) {
                Path candidate = directory.resolve(stem + letter + extension);
                if (Files.isRegularFile(candidate)) {
                    return candidate;
                }
            }
            return null;
        }
    }
}
