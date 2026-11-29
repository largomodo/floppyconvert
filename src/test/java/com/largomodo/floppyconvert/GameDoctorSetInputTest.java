package com.largomodo.floppyconvert;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.largomodo.floppyconvert.core.BatchRunner;
import com.largomodo.floppyconvert.format.CopierFormat;
import com.largomodo.floppyconvert.service.NativeConversionServiceFactory;
import com.largomodo.floppyconvert.snes.generators.SyntheticRomFactory;
import com.largomodo.floppyconvert.snes.generators.SyntheticRomFactory.DspChipset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A folder of Game Doctor floppies as input: a split set is one ROM.
 */
class GameDoctorSetInputTest {

    @TempDir
    Path tempDir;

    @ParameterizedTest
    @ValueSource(strings = {"gd3", "fig"})
    // Three parts of a 20 Mbit ROM, two X-named parts of an 8 Mbit ROM and a whole single-part file: three ROMs.
    void batchConvertsEachSetOnce(String format) throws IOException {
        Path input = Files.createDirectories(tempDir.resolve("input"));
        gameDoctorPartsOf(SyntheticRomFactory.generateLoRom(20, 0, DspChipset.ABSENT, newDir()), input);
        gameDoctorPartsOf(SyntheticRomFactory.generateHiRom(8, 0, DspChipset.ABSENT, newDir()), input);
        gameDoctorPartsOf(SyntheticRomFactory.generateLoRom(4, 0, DspChipset.ABSENT, newDir()), input);
        try (Stream<Path> files = Files.list(input)) {
            assertEquals(List.of("SF20SYNA.078", "SF20SYNB.078", "SF20SYNC.078", "SF4SYN.078", "SF8SYNXA.078", "SF8SYNXB.078"),
                    files.map(file -> file.getFileName().toString()).sorted().toList());
        }
        Path output = tempDir.resolve("output");

        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        ch.qos.logback.classic.Logger logger = (ch.qos.logback.classic.Logger) LoggerFactory.getLogger(BatchRunner.class);
        logger.addAppender(appender);
        int exitCode;
        try {
            exitCode = run(input.toString(), "--output-dir", output.toString(), "--format", format);
        } finally {
            logger.detachAppender(appender);
        }

        assertEquals(0, exitCode);
        assertEquals(List.of("Batch complete: 3 successful, 0 failed"),
                appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList());
        try (Stream<Path> folders = Files.list(output)) {
            assertEquals(List.of("SF20SYNA", "SF4SYN", "SF8SYNXA"),
                    folders.map(folder -> folder.getFileName().toString()).sorted().toList());
        }
    }

    @Test
    // The images of a set are those of the ROM it was made from: same disks, same bytes.
    void imagesOfASetAreThoseOfTheRom() throws IOException {
        Path rom = SyntheticRomFactory.generateLoRom(20, 0, DspChipset.ABSENT, newDir());
        Path setDir = Files.createDirectories(tempDir.resolve("set"));
        gameDoctorPartsOf(rom, setDir);
        Path romDir = Files.createDirectories(tempDir.resolve("rom"));
        Files.copy(rom, romDir.resolve("SF20SYNA.sfc"));

        assertEquals(0, run(setDir.toString(), "--output-dir", tempDir.resolve("out-set").toString(), "--format", "swc"));
        assertEquals(0, run(romDir.toString(), "--output-dir", tempDir.resolve("out-rom").toString(), "--format", "swc"));

        List<Path> fromSet = imagesIn(tempDir.resolve("out-set").resolve("SF20SYNA"));
        List<Path> fromRom = imagesIn(tempDir.resolve("out-rom").resolve("SF20SYNA"));
        assertEquals(2, fromRom.size());
        assertEquals(fromRom.stream().map(image -> image.getFileName().toString()).toList(),
                fromSet.stream().map(image -> image.getFileName().toString()).toList());
        for (int i = 0; i < fromRom.size(); i++) {
            assertArrayEquals(Files.readAllBytes(fromRom.get(i)), Files.readAllBytes(fromSet.get(i)), "disk " + (i + 1));
        }
    }

    @Test
    void firstPartGivenAsASingleFileConvertsTheWholeSet() throws IOException {
        Path setDir = Files.createDirectories(tempDir.resolve("set"));
        gameDoctorPartsOf(SyntheticRomFactory.generateLoRom(20, 0, DspChipset.ABSENT, newDir()), setDir);
        Path output = tempDir.resolve("output");

        assertEquals(0, run(setDir.resolve("SF20SYNA.078").toString(), "--output-dir", output.toString(), "--format", "gd3"));

        // The same two disks the ROM itself gives; part A alone would fit on one
        assertEquals(List.of("SF20SYNA_1.img", "SF20SYNA_2.img"),
                imagesIn(output).stream().map(image -> image.getFileName().toString()).toList());
    }

    @Test
    // A later part is not a ROM: the message says which file to give.
    void laterPartGivenAsASingleFileIsRefusedWithTheNameOfTheFirst() throws IOException {
        Path setDir = Files.createDirectories(tempDir.resolve("set"));
        gameDoctorPartsOf(SyntheticRomFactory.generateLoRom(20, 0, DspChipset.ABSENT, newDir()), setDir);
        Path output = Files.createDirectories(tempDir.resolve("output"));

        java.io.StringWriter err = new java.io.StringWriter();
        CommandLine cli = new CommandLine(new FloppyConvert()).setCaseInsensitiveEnumValuesAllowed(true);
        cli.setErr(new java.io.PrintWriter(err));
        int exitCode = cli.execute(setDir.resolve("SF20SYNB.078").toString(), "--output-dir", output.toString(), "--format", "gd3");
        cli.getErr().flush();

        assertEquals(1, exitCode);
        assertTrue(err.toString().contains("is a later part of a split Game Doctor set; convert its first part: "
                + setDir.resolve("SF20SYNA.078")), err.toString());
        assertEquals(List.of(), imagesIn(output));
    }

    @Test
    // Without its first part a later part cannot be told from any other file: it is tried and fails as a ROM.
    void laterPartWithoutItsFirstPartFailsAsARom() throws IOException {
        Path input = Files.createDirectories(tempDir.resolve("input"));
        gameDoctorPartsOf(SyntheticRomFactory.generateLoRom(20, 0, DspChipset.ABSENT, newDir()), input);
        Files.delete(input.resolve("SF20SYNA.078"));

        assertEquals(1, run(input.toString(), "--output-dir", tempDir.resolve("output").toString(), "--format", "gd3"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"gd3", "fig"})
    // A set with a part missing must not pass as a smaller ROM: the name says how much there has to be.
    void incompleteSetFailsAndWritesNoImage(String format) throws IOException {
        Path input = Files.createDirectories(tempDir.resolve("input"));
        gameDoctorPartsOf(SyntheticRomFactory.generateLoRom(20, 0, DspChipset.ABSENT, newDir()), input);
        Files.delete(input.resolve("SF20SYNC.078"));
        Path output = tempDir.resolve("output");

        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        ch.qos.logback.classic.Logger logger = (ch.qos.logback.classic.Logger) LoggerFactory.getLogger(BatchRunner.class);
        logger.addAppender(appender);
        int exitCode;
        try {
            exitCode = run(input.toString(), "--output-dir", output.toString(), "--format", format);
        } finally {
            logger.detachAppender(appender);
        }

        assertEquals(1, exitCode);
        assertEquals(
                List.of("FAILED: SF20SYNA.078 - OTHER - The name says 20 Mbit, but SF20SYNA.078, SF20SYNB.078 hold"
                                + " 16 Mbit: a part of the Game Doctor set is missing, or the file is misnamed",
                        "Batch complete: 0 successful, 1 failed"),
                appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList());
        try (Stream<Path> files = Files.walk(output)) {
            assertEquals(List.of(), files.filter(Files::isRegularFile).toList());
        }
    }

    @Test
    // The first part on its own is not a small ROM.
    void firstPartWithoutTheOthersFails() throws IOException {
        Path input = Files.createDirectories(tempDir.resolve("input"));
        gameDoctorPartsOf(SyntheticRomFactory.generateLoRom(20, 0, DspChipset.ABSENT, newDir()), input);
        Files.delete(input.resolve("SF20SYNB.078"));
        Files.delete(input.resolve("SF20SYNC.078"));

        assertEquals(1, run(input.resolve("SF20SYNA.078").toString(), "--output-dir",
                Files.createDirectories(tempDir.resolve("output")).toString(), "--format", "gd3"));
        assertEquals(List.of(), imagesIn(tempDir.resolve("output")));
    }

    // Splits rom for a Game Doctor into dir, as the parts on a set of floppies
    private void gameDoctorPartsOf(Path rom, Path dir) throws IOException {
        List<File> parts = new NativeConversionServiceFactory().createRomSplitter().split(rom.toFile(), dir, CopierFormat.GD3);
        assertTrue(!parts.isEmpty());
    }

    private Path newDir() throws IOException {
        return Files.createTempDirectory(tempDir, "gen");
    }

    private static List<Path> imagesIn(Path dir) throws IOException {
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(file -> file.getFileName().toString().endsWith(".img")).sorted().toList();
        }
    }

    private static int run(String... args) {
        return new CommandLine(new FloppyConvert()).setCaseInsensitiveEnumValuesAllowed(true).execute(args);
    }
}
