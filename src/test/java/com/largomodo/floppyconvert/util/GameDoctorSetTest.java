package com.largomodo.floppyconvert.util;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameDoctorSetTest {

    private static final int MBIT = 131072;

    @TempDir
    Path dir;

    @Test
    void aSetIsItsPartsInOrderAndReadsAsTheUnsplitFile() throws IOException {
        byte[] whole = gameDoctorFile(3);
        List<Path> parts = split(whole, "SF3ABC", ".078", 1, 1, 1);

        assertEquals(parts, GameDoctorSet.partsStartingWith(parts.getFirst()));
        assertArrayEquals(whole, GameDoctorSet.read(parts.getFirst()));
        assertFalse(GameDoctorSet.isLaterPart(parts.get(0)));
        assertTrue(GameDoctorSet.isLaterPart(parts.get(1)));
        assertTrue(GameDoctorSet.isLaterPart(parts.get(2)));
        assertEquals(parts.getFirst(), GameDoctorSet.firstPartOf(parts.get(2)));
    }

    @Test
    // The name alone does not make a part: SF2ABCA can be a whole file. It holds what its name says, so it is one.
    void aFileThatHoldsWhatItsNameSaysIsAWholeFile() throws IOException {
        Path a = Files.write(dir.resolve("SF2ABCA.078"), gameDoctorFile(2));

        assertEquals(List.of(), GameDoctorSet.partsStartingWith(a));
        assertArrayEquals(Files.readAllBytes(a), GameDoctorSet.read(a));
    }

    @Test
    // ... also with a neighbour that looks like its second part: that is a file of its own.
    void aWholeFileIsNotJoinedWithANeighbour() throws IOException {
        Path a = Files.write(dir.resolve("SF2ABCA.078"), gameDoctorFile(2));
        Path b = Files.write(dir.resolve("SF2ABCB.078"), new byte[MBIT]);

        assertEquals(List.of(), GameDoctorSet.partsStartingWith(a));
        assertFalse(GameDoctorSet.isLaterPart(b));
        assertEquals(512 + 2 * MBIT, GameDoctorSet.read(a).length);
    }

    @Test
    void aFirstFileWithoutTheHeaderDoesNotStartASet() throws IOException {
        Path a = Files.write(dir.resolve("SF2ABCA.078"), new byte[MBIT]);
        Path b = Files.write(dir.resolve("SF2ABCB.078"), new byte[MBIT]);

        assertEquals(List.of(), GameDoctorSet.partsStartingWith(a));
        assertFalse(GameDoctorSet.isLaterPart(b));
        assertArrayEquals(Files.readAllBytes(a), GameDoctorSet.read(a));
    }

    @Test
    // A second file with a header of its own is not a part, so the first stands alone, as an incomplete set.
    void aSecondFileWithItsOwnHeaderIsNotAPart() throws IOException {
        Path a = Files.write(dir.resolve("SF2ABCA.078"), gameDoctorFile(1));
        Path b = Files.write(dir.resolve("SF2ABCB.078"), gameDoctorFile(1));

        assertEquals(List.of(), GameDoctorSet.partsStartingWith(a));
        assertFalse(GameDoctorSet.isLaterPart(b));
    }

    @Test
    void aSetEndsAtTheFirstMissingLetter() throws IOException {
        List<Path> parts = split(gameDoctorFile(4), "SF4ABC", ".078", 1, 1, 1, 1);
        Files.delete(parts.get(2));

        assertEquals(parts.subList(0, 2), GameDoctorSet.partsStartingWith(parts.getFirst()));
        assertFalse(GameDoctorSet.isLaterPart(parts.get(3)), "D does not belong to a set without C");
    }

    @Test
    void aSetWithItsLastPartMissingIsRefused() throws IOException {
        List<Path> parts = split(gameDoctorFile(3), "SF3ABC", ".078", 1, 1, 1);
        Files.delete(parts.get(2));

        IOException e = assertThrows(GameDoctorSet.SizeMismatchException.class,
                () -> GameDoctorSet.read(parts.getFirst()));

        assertEquals("The name says 3 Mbit, but SF3ABCA.078, SF3ABCB.078 hold 2 Mbit: a part of the Game Doctor set"
                + " is missing, or the file is misnamed", e.getMessage());
    }

    @Test
    // The first part alone looks like a whole file; its name gives it away.
    void aFirstPartWithoutTheOthersIsRefused() throws IOException {
        List<Path> parts = split(gameDoctorFile(3), "SF3ABC", ".078", 1, 1, 1);
        Files.delete(parts.get(1));
        Files.delete(parts.get(2));

        IOException e = assertThrows(GameDoctorSet.SizeMismatchException.class,
                () -> GameDoctorSet.read(parts.getFirst()));

        assertEquals("The name says 3 Mbit, but SF3ABCA.078 holds 1 Mbit: a part of the Game Doctor set is missing,"
                + " or the file is misnamed", e.getMessage());
    }

    @Test
    // A stray or wrong part can make a set too large as well.
    void aSetThatHoldsMoreThanItsNameSaysIsRefused() throws IOException {
        List<Path> parts = split(gameDoctorFile(3), "SF2ABC", ".078", 1, 1, 1);

        assertThrows(GameDoctorSet.SizeMismatchException.class, () -> GameDoctorSet.read(parts.getFirst()));
    }

    @Test
    // ucon64 rounds the size in the name down, so a body that is not a whole number of Mbit counts by its
    // whole Mbit; the header does not count at all.
    void theSizeIsTheBodyInWholeMbit() throws IOException {
        Path over = Files.write(dir.resolve("SF5ABC"), Arrays.copyOf(gameDoctorFile(6), 512 + 5 * MBIT + 90112));
        Path under = Files.write(dir.resolve("SF5XYZ"), Arrays.copyOf(gameDoctorFile(6), 512 + 6 * MBIT - 256));

        assertEquals(512 + 5 * MBIT + 90112, GameDoctorSet.read(over).length);
        assertEquals(512 + 6 * MBIT - 256, GameDoctorSet.read(under).length);
    }

    @Test
    // SF12ABC is 12 Mbit of "ABC" or 1 Mbit of "2ABC": the name cannot tell, so either size is taken.
    void aNameWhoseSecondDigitMayBelongToTheIdAllowsBothSizes() throws IOException {
        Path one = Files.write(dir.resolve("SF12ABC"), gameDoctorFile(1));
        Path twelve = Files.write(dir.resolve("SF12ABD"), gameDoctorFile(12));
        Path two = Files.write(dir.resolve("SF12ABE"), gameDoctorFile(2));

        assertEquals(512 + MBIT, GameDoctorSet.read(one).length);
        assertEquals(512 + 12 * MBIT, GameDoctorSet.read(twelve).length);
        IOException e = assertThrows(GameDoctorSet.SizeMismatchException.class, () -> GameDoctorSet.read(two));
        assertTrue(e.getMessage().startsWith("The name says 12 Mbit, but SF12ABE holds 2 Mbit"), e.getMessage());
    }

    @Test
    // The size rule is the Game Doctor's naming rule: without such a name, or without the header, a file is
    // read as it is and never joined.
    void filesThatAreNotNamedOrHeaderedLikeAGameDoctorFileAreReadAsTheyAre() throws IOException {
        Path plain = Files.writeString(dir.resolve("SF32ABC.078"), "a plain file with a Game Doctor name");
        Path title = Files.write(dir.resolve("SF2 Turbo hack.sfc"), gameDoctorFile(4));
        Path otherA = Files.write(dir.resolve("DUMPA.078"), gameDoctorFile(1));
        Path otherB = Files.write(dir.resolve("DUMPB.078"), new byte[MBIT]);

        assertArrayEquals(Files.readAllBytes(plain), GameDoctorSet.read(plain));
        assertEquals(512 + 4 * MBIT, GameDoctorSet.read(title).length);
        assertEquals(List.of(), GameDoctorSet.partsStartingWith(otherA));
        assertFalse(GameDoctorSet.isLaterPart(otherB));
        assertEquals(512 + MBIT, GameDoctorSet.read(otherA).length);
    }

    @Test
    // Below 10 Mbit the part letter follows an X; the stem is then everything before the letter.
    void xPaddedNamesAndNamesWithoutAnExtensionAreSetsToo() throws IOException {
        List<Path> x = split(gameDoctorFile(8), "SF8BOMX", ".078", 4, 4);
        List<Path> bare = split(gameDoctorFile(16), "SF16GAM", "", 8, 8);

        assertEquals(x, GameDoctorSet.partsStartingWith(x.getFirst()));
        assertEquals(bare, GameDoctorSet.partsStartingWith(bare.getFirst()));
        assertTrue(GameDoctorSet.isLaterPart(x.get(1)));
        assertTrue(GameDoctorSet.isLaterPart(bare.get(1)));
    }

    @Test
    void lowerCaseNamesAreSetsToo() throws IOException {
        List<Path> parts = split(gameDoctorFile(2), "sf2abc", ".078", 1, 1);
        Path a = Files.move(parts.get(0), dir.resolve("sf2abca.078"));
        Path b = Files.move(parts.get(1), dir.resolve("sf2abcb.078"));

        assertEquals(List.of(a, b), GameDoctorSet.partsStartingWith(a));
        assertTrue(GameDoctorSet.isLaterPart(b));
    }

    @Test
    void partsWhoseLettersDifferInCaseStillBelongTogether() throws IOException {
        List<Path> parts = split(gameDoctorFile(2), "SF2ABC", ".078", 1, 1);
        Path b = Files.move(parts.get(1), dir.resolve("SF2ABCb.078"));
        Assumptions.assumeFalse(Files.exists(dir.resolve("SF2ABCB.078")), "needs a case-sensitive file system");

        assertEquals(List.of(parts.getFirst(), b), GameDoctorSet.partsStartingWith(parts.getFirst()));
        assertTrue(GameDoctorSet.isLaterPart(b));
    }

    @Test
    // Parts belong together by the whole name: another stem or another extension is another file.
    void neighboursWithAnotherStemOrExtensionAreNotParts() throws IOException {
        Path a = Files.write(dir.resolve("SF2ABCA.078"), Arrays.copyOf(gameDoctorFile(2), 512 + MBIT));
        Files.write(dir.resolve("SF2ABXB.078"), new byte[MBIT]);
        Files.write(dir.resolve("SF2ABCB.058"), new byte[MBIT]);
        Files.write(dir.resolve("SF2ABCB"), new byte[MBIT]);

        assertEquals(List.of(), GameDoctorSet.partsStartingWith(a));
    }

    @Test
    void aLaterPartWithoutItsFirstPartIsNotPartOfASet() throws IOException {
        Path b = Files.write(dir.resolve("SF2ABCB.078"), new byte[MBIT]);

        assertFalse(GameDoctorSet.isLaterPart(b));
        assertNull(GameDoctorSet.firstPartOf(b));
    }

    @Test
    void namesThatDoNotEndInALetterAreNeverParts() throws IOException {
        Path digit = Files.write(dir.resolve("SF2SFA2"), Arrays.copyOf(gameDoctorFile(2), 512 + MBIT));
        Files.write(dir.resolve("SF2SFA3"), new byte[MBIT]);

        assertEquals(List.of(), GameDoctorSet.partsStartingWith(digit));
    }

    @Test
    void aFileGivenByARelativeNameFindsItsNeighbours() throws IOException {
        // Below the working directory: the temporary directory may be on another drive, which no relative path reaches.
        Path relativeDir = Files.createTempDirectory(Files.createDirectories(Path.of("target")), "set");
        byte[] whole = gameDoctorFile(2);
        Path a = relativeDir.resolve("SF2ABCA.078");
        Path b = relativeDir.resolve("SF2ABCB.078");
        try {
            Files.write(a, Arrays.copyOfRange(whole, 0, 512 + MBIT));
            Files.write(b, Arrays.copyOfRange(whole, 512 + MBIT, whole.length));

            assertFalse(a.isAbsolute());
            assertEquals(2, GameDoctorSet.partsStartingWith(a).size());
        } finally {
            Files.deleteIfExists(a);
            Files.deleteIfExists(b);
            Files.deleteIfExists(relativeDir);
        }
    }

    @Test
    // An unreadable part is still a part: the set fails once, on its first part, and says which file it is.
    void anUnreadablePartIsReportedWhenTheSetIsRead() throws IOException {
        List<Path> parts = split(gameDoctorFile(3), "SF3ABC", ".078", 1, 1, 1);
        Path b = parts.get(1);
        Assumptions.assumeTrue(b.toFile().setReadable(false) && !Files.isReadable(b),
                "needs a file system that can deny read access (not Windows, not root)");
        try {
            assertEquals(parts, GameDoctorSet.partsStartingWith(parts.getFirst()));
            assertTrue(GameDoctorSet.isLaterPart(b));
            assertTrue(GameDoctorSet.isLaterPart(parts.get(2)));
            AccessDeniedException e = assertThrows(AccessDeniedException.class, () -> GameDoctorSet.read(parts.getFirst()));
            assertEquals(b.toString(), e.getFile());
        } finally {
            b.toFile().setReadable(true);
        }
    }

    // Header and a body of the given size whose every byte depends on its position
    private static byte[] gameDoctorFile(int mbit) {
        byte[] file = new byte[512 + mbit * MBIT];
        byte[] magic = "GAME DOCTOR SF 3".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(magic, 0, file, 0, magic.length);
        for (int i = 512; i < file.length; i++) {
            file[i] = (byte) (i * 7 + i / 4096);
        }
        return file;
    }

    // Cuts whole into parts of the given sizes in Mbit, named stem + A, B, ... + extension; the first keeps the header
    private List<Path> split(byte[] whole, String stem, String extension, int... partMbit) throws IOException {
        List<Path> parts = new ArrayList<>();
        int offset = 0;
        for (int i = 0; i < partMbit.length; i++) {
            int length = partMbit[i] * MBIT + (i == 0 ? 512 : 0);
            parts.add(Files.write(dir.resolve(stem + (char) ('A' + i) + extension),
                    Arrays.copyOfRange(whole, offset, offset + length)));
            offset += length;
        }
        return parts;
    }
}
