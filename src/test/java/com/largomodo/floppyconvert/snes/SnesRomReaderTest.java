package com.largomodo.floppyconvert.snes;

import com.largomodo.floppyconvert.E2ETestRomRegistry;
import com.largomodo.floppyconvert.snes.generators.ReferenceInterleaver;
import com.largomodo.floppyconvert.snes.generators.RomDataGenerator;
import com.largomodo.floppyconvert.snes.generators.SyntheticRomFactory;
import com.largomodo.floppyconvert.snes.generators.SyntheticRomFactory.DspChipset;
import net.jqwik.api.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class SnesRomReaderTest {

    enum Kind {
        LOROM_8(false, false, Gd3Interleave.NONE),
        HIROM_16(true, false, Gd3Interleave.GLOBAL),
        HIROM_24(true, false, Gd3Interleave.TWO_REGION_24),
        EXTENDED_HIROM_48(true, true, Gd3Interleave.EXTENDED),
        EXTENDED_LOROM_48(false, true, Gd3Interleave.NONE);

        final boolean hiRom;
        final boolean extended;
        final Gd3Interleave nativeScheme;

        Kind(boolean hiRom, boolean extended, Gd3Interleave nativeScheme) {
            this.hiRom = hiRom;
            this.extended = extended;
            this.nativeScheme = nativeScheme;
        }
    }

    enum CopierHeader {NONE, SMC, GD3}

    private final SnesRomReader reader = new SnesRomReader();
    @TempDir
    Path tempDir;

    // Over (type, extended) x (no header, SMC header, GD3 header) x (linear, interleaved):
    // detection and the linear body must not depend on the copier header or the source interleave.
    static Stream<Arguments> detectionMatrix() {
        Stream.Builder<Arguments> cases = Stream.builder();
        for (Kind kind : Kind.values()) {
            for (CopierHeader header : CopierHeader.values()) {
                cases.add(Arguments.of(kind, header, false));
                // Synthetic extended images carry map byte 0x25, which the interleave probe does not accept;
                // real interleaved extended dumps are covered by the sf48Tal fixture test.
                if (kind.hiRom && !kind.extended) {
                    cases.add(Arguments.of(kind, header, true));
                }
            }
        }
        return cases.build();
    }

    @ParameterizedTest(name = "{0} / {1} header / interleaved={2}")
    @MethodSource("detectionMatrix")
    void readerRecoversLinearBodyAndDetection(Kind kind, CopierHeader header, boolean interleaved) throws IOException {
        byte[] linear = Files.readAllBytes(generate(kind));
        byte[] body = linear;
        if (interleaved) {
            // ucon64 uses the Game Doctor tables only for GD3 and headerless files; any other copier header means GLOBAL
            Gd3Interleave scheme = header == CopierHeader.SMC ? Gd3Interleave.GLOBAL : kind.nativeScheme;
            body = ReferenceInterleaver.interleave(linear, scheme);
        }
        Path file = tempDir.resolve("matrix.sfc");
        Files.write(file, withHeader(body, header));

        SnesRom rom = reader.load(file);

        assertEquals(kind.hiRom ? RomType.HiROM : RomType.LoROM, rom.type());
        assertEquals(kind.extended ? SnesRom.EXTENDED_BASE : 0, rom.headerBase());
        assertEquals(interleaved, rom.interleavedSource());
        assertEquals(header == CopierHeader.GD3, rom.gd3Headered());
        assertArrayEquals(linear, rom.rawData(), "rawData must be the linear body");
    }

    static Stream<Arguments> kindsAndHeaders() {
        return Arrays.stream(Kind.values())
                .flatMap(kind -> Stream.of(CopierHeader.SMC, CopierHeader.GD3).map(header -> Arguments.of(kind, header)));
    }

    // Under @TempDir so the multi-megabyte fixtures are removed afterwards.
    @ParameterizedTest(name = "{0} / {1} header")
    @MethodSource("kindsAndHeaders")
    void detectionIsInvariantUnderAddingACopierHeader(Kind kind, CopierHeader header) throws IOException {
        Path dir = Files.createDirectories(tempDir.resolve("invariance"));
        byte[] linear = Files.readAllBytes(generate(kind, dir));
        Path bare = dir.resolve("bare-" + kind + header + ".sfc");
        Path headered = dir.resolve("headered-" + kind + header + ".sfc");
        Files.write(bare, linear);
        Files.write(headered, withHeader(linear, header));

        SnesRom a = reader.load(bare);
        SnesRom b = reader.load(headered);
        assertEquals(a.type(), b.type(), "type");
        assertEquals(a.headerBase(), b.headerBase(), "header base");
        assertEquals(a.title(), b.title(), "title");
        assertEquals(a.rawData().length, b.rawData().length, "body length");
    }

    @Test
    // Equal LoROM and HiROM scores resolve to LoROM.
    void identicalHeadersAtBothPositionsLoadAsLoRom() throws IOException {
        byte[] data = Files.readAllBytes(generate(Kind.LOROM_8));
        System.arraycopy(data, 0x7FB0, data, 0xFFB0, 0x50);
        Path file = tempDir.resolve("both-headers.sfc");
        Files.write(file, data);

        assertEquals(RomType.LoROM, reader.load(file).type());
    }

    @Test
    // Some HiROMs carry a copy of their header at the LoROM position whose checksum pair is the filler FFFF/0000
    // (Mario's Early Years - Fun with Numbers, Super Fire Pro Wrestling Special). ucon64 scores that pair one
    // point below a real one (check_banktype, snes.c 5673), which is what makes the real header win.
    void fillerChecksumPairAtTheLoRomPositionDoesNotTurnAHiRomIntoLoRom() throws IOException {
        byte[] data = Files.readAllBytes(generate(Kind.HIROM_16));
        System.arraycopy(data, 0xFFB0, data, 0x7FB0, 0x50);
        data[0x7FB0 + 0x2C] = (byte) 0xFF;
        data[0x7FB0 + 0x2D] = (byte) 0xFF;
        data[0x7FB0 + 0x2E] = 0x00;
        data[0x7FB0 + 0x2F] = 0x00;
        Path file = tempDir.resolve("filler-pair.sfc");
        Files.write(file, data);

        SnesRom rom = reader.load(file);

        assertEquals(RomType.HiROM, rom.type());
        assertFalse(rom.interleavedSource());
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {93, 96})
    // Street Fighter Alpha 2 repeats its header at all four positions; the size alone must make it the 96 Mbit
    // LoROM class, or the extended probe turns it into a HiROM no Game Doctor layout exists for.
    void sizes93To96MbitAreLoRomWhateverTheHeadersSay(int sizeMbit) throws IOException {
        Path dir = Files.createDirectories(tempDir.resolve("lo" + sizeMbit));
        Path file = SyntheticRomFactory.generateLoRom(sizeMbit, SyntheticRomFactory.SRAM_0KB, DspChipset.ABSENT, dir);
        byte[] data = Files.readAllBytes(file);
        for (int position : new int[]{0xFFB0, 0x407FB0, 0x40FFB0}) {
            System.arraycopy(data, 0x7FB0, data, position, 0x50);
        }
        Files.write(file, data);

        SnesRom rom = reader.load(file);

        assertEquals(RomType.LoROM, rom.type());
        assertEquals(0, rom.headerBase());
        assertTrue(Gd3Layout.of(rom).isLoRom96());
    }

    @Test
    // 0x7FC5 is the sixth title character of a LoROM header, not a map byte: in a HiROM it is plain data and
    // must not make the LoROM position win. (0x7FB0-0x7FFF is zeroed so nothing else there scores.)
    void dataByte0x25AtTheLoRomTitlePositionDoesNotTurnAHiRomIntoLoRom() throws IOException {
        Path dir = Files.createDirectories(tempDir.resolve("title-byte"));
        Path file = SyntheticRomFactory.generateHiRom(8, SyntheticRomFactory.SRAM_0KB, DspChipset.ABSENT, dir);
        byte[] data = Files.readAllBytes(file);
        Arrays.fill(data, 0x7FB0, 0x8000, (byte) 0);
        data[0x7FC5] = 0x25;
        Files.write(file, data);

        assertEquals(RomType.HiROM, reader.load(file).type());
    }

    @Test
    // Map mode 0x25 marks Extended HiROM: with a plain HiROM map byte in the base-0 header, the extended header
    // is the one that says so and must win.
    void extendedMapModeMakesTheExtendedHeaderWin() throws IOException {
        byte[] data = Files.readAllBytes(generate(Kind.EXTENDED_HIROM_48));
        data[0xFFB0 + 0x25] = 0x21;
        Path file = tempDir.resolve("ex-map-mode.sfc");
        Files.write(file, data);

        SnesRom rom = reader.load(file);

        assertEquals(RomType.HiROM, rom.type());
        assertEquals(SnesRom.EXTENDED_BASE, rom.headerBase());
    }

    @Test
    void extendedHeaderAloneIsFound() throws IOException {
        Path singleHeader = tempDir.resolve("single");
        Files.createDirectories(singleHeader);
        // One extended header only, no copy at the base-0 positions
        byte[] data = Files.readAllBytes(generate(Kind.EXTENDED_HIROM_48));
        Arrays.fill(data, 0xFFB0, 0xFFB0 + 0x50, (byte) 0);
        Path file = singleHeader.resolve("single-header.sfc");
        Files.write(file, data);

        SnesRom rom = reader.load(file);

        assertEquals(RomType.HiROM, rom.type());
        assertEquals(SnesRom.EXTENDED_BASE, rom.headerBase());
        assertFalse(rom.interleavedSource());
    }

    // ucon64 knows these dumps by the CRC32 of their first 512 bytes: LoROMs with a HiROM map byte or a garbage
    // header, which the map rule alone would take for interleaved (snes_check_interleaved, snes.c 3770-3779).
    @ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(longs = {
            0xc3194ad7L, 0x89d09a77L, 0xd3095af3L, 0x9b161d4dL, 0x6910700aL, 0x447df9d5L, 0x02f401dfL, 0xf423997aL,
            0xfa83b519L, 0xf3aa1ecaL, 0xaad23842L, 0x422c95c4L, 0x7a44bd18L, 0xf0bf8d7cL, 0x8e1933d0L, 0xe2b95725L})
    void knownLoRomDumpWithAHiRomMapByteIsNotDeinterleaved(long crc) throws IOException {
        byte[] data = Files.readAllBytes(generate(Kind.LOROM_8));
        data[0x7FB0 + 0x25] = 0x21;
        Path asIs = Files.write(tempDir.resolve("map21.sfc"), data);
        assertTrue(reader.load(asIs).interleavedSource(), "without the CRC the map byte means interleaved");

        forgeCrcOfFirst512Bytes(data, crc);
        Path known = Files.write(tempDir.resolve("known.sfc"), data);

        SnesRom rom = reader.load(known);

        assertFalse(rom.interleavedSource());
        assertEquals(RomType.LoROM, rom.type());
        assertArrayEquals(data, rom.rawData());
    }

    // An extended HiROM dumped by a Super UFO is known by CRC too: its header base is extended and its map byte
    // is read from where interleaving put the extended header (snes.c 3841-3847).
    @ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(longs = {0x9f1d6284L, 0xfe536fc9L})
    void knownExtendedSuperUfoDumpIsDeinterleavedWithAnExtendedBase(long crc) throws IOException {
        byte[] linear = Files.readAllBytes(generate(Kind.EXTENDED_HIROM_48));
        // As in the real Dai Kaiju Monogatari 2 dump: map type 0x35 in the extended header only, so the dump
        // is recognised by the byte read from there and not by the one at the base-0 position
        linear[0xFFB0 + 0x25] = (byte) 0xFF;
        linear[0x40FFB0 + 0x25] = 0x35;
        byte[] interleaved = new SnesInterleaver().interleaveUfoHiRom(linear);
        forgeCrcOfFirst512Bytes(interleaved, crc);
        // The four forged bytes sit in the upper half of the first 64 KB block
        System.arraycopy(interleaved, 508, linear, 0x8000 + 508, 4);
        byte[] ufoFile = new byte[512 + interleaved.length];
        System.arraycopy(interleaved, 0, ufoFile, 512, interleaved.length);
        Path file = Files.write(tempDir.resolve("extended.ufo"), ufoFile);

        SnesRom rom = reader.load(file);

        assertTrue(rom.interleavedSource());
        assertEquals(RomType.HiROM, rom.type());
        assertEquals(SnesRom.EXTENDED_BASE, rom.headerBase());
        assertArrayEquals(linear, rom.rawData());
    }

    // Sets bytes 508 to 511 so that the CRC32 of the first 512 bytes is the given one
    private static void forgeCrcOfFirst512Bytes(byte[] data, long target) {
        int[] table = new int[256];
        for (int n = 0; n < 256; n++) {
            int c = n;
            for (int k = 0; k < 8; k++) {
                c = (c & 1) != 0 ? 0xEDB88320 ^ (c >>> 1) : c >>> 1;
            }
            table[n] = c;
        }
        java.util.zip.CRC32 prefix = new java.util.zip.CRC32();
        prefix.update(data, 0, 508);
        int register = ~(int) prefix.getValue();
        int want = ~(int) target;
        int[] index = new int[4];
        for (int i = 3; i >= 0; i--) {
            int top = want >>> 24;
            int found = 0;
            while (table[found] >>> 24 != top) {
                found++;
            }
            index[i] = found;
            want = (want ^ table[found]) << 8;
        }
        for (int i = 0; i < 4; i++) {
            data[508 + i] = (byte) (register ^ index[i]);
            register = table[index[i]] ^ (register >>> 8);
        }
        java.util.zip.CRC32 check = new java.util.zip.CRC32();
        check.update(data, 0, 512);
        assertEquals(target, check.getValue(), "forged CRC");
    }

    @Test
    void realSf48TalIsDetectedAsInterleavedExtendedHiRomWithGd3Header() throws IOException {
        Path file = realOrSkip(E2ETestRomRegistry.GD3_SF48TAL);

        SnesRom rom = reader.load(file);

        assertEquals(RomType.HiROM, rom.type());
        assertEquals(SnesRom.EXTENDED_BASE, rom.headerBase());
        assertTrue(rom.interleavedSource());
        assertTrue(rom.gd3Headered());
        assertEquals("ToP English (C) DeJap", rom.title());
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {E2ETestRomRegistry.GD3_SF96SOE, E2ETestRomRegistry.GD3_SF96SFA2})
    void real96MbitGd3FilesAreLinearLoRom(String resource) throws IOException {
        Path file = realOrSkip(resource);

        SnesRom rom = reader.load(file);

        assertEquals(RomType.LoROM, rom.type());
        assertEquals(0, rom.headerBase());
        assertFalse(rom.interleavedSource());
        assertTrue(rom.gd3Headered());
        assertEquals(96 * SnesConstants.MBIT, rom.rawData().length);
    }

    @Test
    void realTalesOfPhantasiaLCaseIsExtendedHiRom() throws IOException {
        Path file = realOrSkip(E2ETestRomRegistry.TALES_OF_PHANTASIA_LCASE);

        SnesRom rom = reader.load(file);

        assertEquals(RomType.HiROM, rom.type());
        assertEquals(SnesRom.EXTENDED_BASE, rom.headerBase());
    }

    private Path generate(Kind kind) throws IOException {
        return generate(kind, Files.createTempDirectory(tempDir, "gen-"));
    }

    private static Path generate(Kind kind, Path dir) throws IOException {
        return switch (kind) {
            case LOROM_8 -> SyntheticRomFactory.generateLoRom(8, SyntheticRomFactory.SRAM_0KB, DspChipset.ABSENT, dir);
            case HIROM_16 -> SyntheticRomFactory.generateHiRom(16, SyntheticRomFactory.SRAM_0KB, DspChipset.ABSENT, dir);
            case HIROM_24 -> SyntheticRomFactory.generateHiRom(24, SyntheticRomFactory.SRAM_0KB, DspChipset.ABSENT, dir);
            case EXTENDED_HIROM_48 -> SyntheticRomFactory.generateExHiRom(48, SyntheticRomFactory.SRAM_0KB, DspChipset.ABSENT, "SYNEX48T0", dir);
            case EXTENDED_LOROM_48 -> SyntheticRomFactory.generateExLoRom(48, SyntheticRomFactory.SRAM_0KB, DspChipset.ABSENT, "SYNEXLO48", dir);
        };
    }

    private static byte[] withHeader(byte[] body, CopierHeader header) {
        if (header == CopierHeader.NONE) {
            return body;
        }
        byte[] out = new byte[512 + body.length];
        if (header == CopierHeader.GD3) {
            byte[] magic = "GAME DOCTOR SF 3".getBytes(StandardCharsets.US_ASCII);
            System.arraycopy(magic, 0, out, 0, magic.length);
        }
        System.arraycopy(body, 0, out, 512, body.length);
        return out;
    }

    private Path realOrSkip(String resource) throws IOException {
        try (InputStream in = SnesRomReaderTest.class.getResourceAsStream(resource)) {
            assumeTrue(in != null, "real fixture absent: " + resource);
            Path target = tempDir.resolve(resource.substring(resource.lastIndexOf('/') + 1));
            Files.copy(in, target);
            return target;
        }
    }

    @Property
    void loRomDataIsDetectedAsLoRom(@ForAll("loRomData") byte[] data) throws Exception {
        Path tempFile = writeToTempFile(data);
        try {
            SnesRom rom = reader.load(tempFile);
            assertEquals(RomType.LoROM, rom.type(), "LoROM data should be detected as LoROM");
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    @Property
    void hiRomDataIsDetectedAsHiRom(@ForAll("hiRomData") byte[] data) throws Exception {
        Path tempFile = writeToTempFile(data);
        try {
            SnesRom rom = reader.load(tempFile);
            assertEquals(RomType.HiROM, rom.type(), "HiROM data should be detected as HiROM");
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    @Property
    void copierHeaderIsStrippedCorrectly(@ForAll("loRomDataWithCopierHeader") byte[] data) throws Exception {
        Path tempFile = writeToTempFile(data);
        try {
            SnesRom rom = reader.load(tempFile);
            assertEquals(data.length - 512, rom.rawData().length,
                    "Copier header should be stripped, leaving original ROM size");
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    @Property
    void sramSizeIsCalculatedCorrectly(@ForAll("sramSizeByte") int sramSizeByte) throws Exception {
        byte[] data = createRomWithSramSize((byte) sramSizeByte);
        Path tempFile = writeToTempFile(data);
        try {
            SnesRom rom = reader.load(tempFile);
            int expectedSram = (sramSizeByte == 0) ? 0 : (1024 << sramSizeByte);
            assertEquals(expectedSram, rom.sramSize(),
                    "SRAM size should be calculated as: sramSizeByte == 0 ? 0 : 1KB << sramSizeByte");
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    @Test
    // A ROM whose checksum and complement do not add up is refused by type, which the batch log reports as CHECKSUM.
    void corruptedChecksumComplementIsRejected() throws IOException {
        Path romPath = SyntheticRomFactory.generateLoRom(8, 0, DspChipset.ABSENT, "SYNBADSUM", tempDir);
        byte[] data = Files.readAllBytes(romPath);
        data[0x7FDC] ^= 0x01; // complement low byte of the LoROM header
        Files.write(romPath, data);

        assertThrows(InvalidChecksumException.class, () -> reader.load(romPath));
    }

    @Test
    void hiRomWith32MbitAndSramIsDetectedAsHiRom() throws IOException {
        Path romPath = SyntheticRomFactory.generateHiRom(32, 8, DspChipset.ABSENT, "SYNHI32T8", tempDir);

        SnesRom rom = reader.load(romPath);
        assertEquals(RomType.HiROM, rom.type(), "32Mbit HiROM should be detected as HiROM");
        assertTrue(rom.sramSize() > 0, "32Mbit HiROM with SRAM should have SRAM");
    }

    @Test
    void loRomWith4MbitIsDetectedAsLoRom() throws IOException {
        Path romPath = SyntheticRomFactory.generateLoRom(4, 0, DspChipset.ABSENT, "SYNLO4T0", tempDir);

        SnesRom rom = reader.load(romPath);
        assertEquals(RomType.LoROM, rom.type(), "4Mbit LoROM should be detected as LoROM");
    }

    @Test
    void tooSmallRomThrowsIOException() {
        byte[] tooSmall = new byte[100];
        Path tempFile = null;
        try {
            tempFile = writeToTempFile(tooSmall);
            Path finalTempFile = tempFile;
            assertThrows(IOException.class, () -> reader.load(finalTempFile),
                    "ROM too small to contain valid header should throw IOException");
        } catch (IOException e) {
            fail("Failed to create temp file for test");
        } finally {
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException ignored) {
                }
            }
        }
    }

    @Provide
    Arbitrary<byte[]> loRomData() {
        return RomDataGenerator.loRomData();
    }

    @Provide
    Arbitrary<byte[]> hiRomData() {
        return RomDataGenerator.hiRomData();
    }

    @Provide
    Arbitrary<byte[]> loRomDataWithCopierHeader() {
        return RomDataGenerator.withCopierHeader(RomDataGenerator.loRomData());
    }

    @Provide
    Arbitrary<Integer> sramSizeByte() {
        return Arbitraries.integers().between(0, 7);
    }

    private Path writeToTempFile(byte[] data) throws IOException {
        Path tempFile = Files.createTempFile("snes-rom-test-", ".sfc");
        Files.write(tempFile, data);
        return tempFile;
    }

    private byte[] createRomWithSramSize(byte sramSize) {
        int headerBase = 0x7FB0;
        int size = headerBase + 0x50;
        byte[] data = new byte[size];

        Arrays.fill(data, (byte) 0xFF);

        writeString(data, headerBase + 0x10, "TEST ROM            ", 21);
        data[headerBase + 0x25] = 0x20;
        data[headerBase + 0x26] = 0x00;
        data[headerBase + 0x27] = 0x09;
        data[headerBase + 0x28] = sramSize;
        data[headerBase + 0x29] = 0x01;
        data[headerBase + 0x2A] = 0x00;
        data[headerBase + 0x2B] = 0x00;

        int checksum = calculateChecksum(data);
        int complement = checksum ^ 0xFFFF;
        writeWord(data, headerBase + 0x2C, complement);
        writeWord(data, headerBase + 0x2E, checksum);

        data[headerBase + 0x3C] = (byte) 0x00;
        data[headerBase + 0x3D] = (byte) 0x80;

        return data;
    }

    private void writeString(byte[] data, int offset, String s, int maxLen) {
        byte[] bytes = s.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        int len = Math.min(bytes.length, maxLen);
        System.arraycopy(bytes, 0, data, offset, len);
    }

    private void writeWord(byte[] data, int offset, int value) {
        data[offset] = (byte) (value & 0xFF);
        data[offset + 1] = (byte) ((value >> 8) & 0xFF);
    }

    private int calculateChecksum(byte[] data) {
        int sum = 0;
        for (byte b : data) {
            sum += (b & 0xFF);
        }
        return sum & 0xFFFF;
    }
}
