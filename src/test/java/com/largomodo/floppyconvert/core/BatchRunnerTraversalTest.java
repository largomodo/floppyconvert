package com.largomodo.floppyconvert.core;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.FileVisitResult;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The visitor callbacks a real file system rarely or never triggers on demand.
 */
class BatchRunnerTraversalTest {

    @TempDir
    Path root;

    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

    @BeforeEach
    void attach() {
        appender.start();
        ((Logger) LoggerFactory.getLogger(BatchRunner.class)).addAppender(appender);
    }

    @AfterEach
    void detach() {
        ((Logger) LoggerFactory.getLogger(BatchRunner.class)).detachAppender(appender);
    }

    @Test
    void directoryWhoseListingBreaksOffIsSkippedAndTheWalkGoesOn() {
        BatchRunner.RomCollector collector = new BatchRunner.RomCollector(root);

        FileVisitResult result = collector.postVisitDirectory(root.resolve("sub"), new IOException("Input/output error"));

        assertEquals(FileVisitResult.CONTINUE, result);
        assertEquals(1, collector.skipped());
        assertEquals(List.of("SKIPPED: sub - cannot read - Input/output error"), messages());
    }

    @Test
    void directoryThatWasListedCompletelyIsNotASkip() {
        BatchRunner.RomCollector collector = new BatchRunner.RomCollector(root);

        collector.postVisitDirectory(root.resolve("sub"), null);

        assertEquals(0, collector.skipped());
        assertEquals(List.of(), messages());
    }

    @Test
    void theRootWhoseListingBreaksOffIsShownAsADot() {
        BatchRunner.RomCollector collector = new BatchRunner.RomCollector(root);

        collector.postVisitDirectory(root, new IOException("Input/output error"));

        assertEquals(List.of("SKIPPED: . - cannot read - Input/output error"), messages());
    }

    @Test
    void theRootThatCannotBeOpenedEndsTheWalk() {
        BatchRunner.RomCollector collector = new BatchRunner.RomCollector(root);
        AccessDeniedException denied = new AccessDeniedException(root.toString());

        assertSame(denied, assertThrows(IOException.class, () -> collector.visitFileFailed(root, denied)));
        assertEquals(0, collector.skipped());
    }

    @Test
    void theSamePathIsReportedOnce() throws IOException {
        BatchRunner.RomCollector collector = new BatchRunner.RomCollector(root);
        Path sub = root.resolve("sub");

        assertEquals(FileVisitResult.CONTINUE, collector.visitFileFailed(sub, new AccessDeniedException(sub.toString())));
        collector.postVisitDirectory(sub, new IOException("again"));

        assertEquals(1, collector.skipped());
        assertEquals(List.of("SKIPPED: sub - cannot read - access denied"), messages());
    }

    @Test
    // A file system exception's message is only the path, so the reason is taken from its kind or its reason field
    void reasonsAreWordsNotPathsOrClassNames() {
        assertEquals("access denied", BatchRunner.describe(new AccessDeniedException("/x/y")));
        assertEquals("does not exist", BatchRunner.describe(new NoSuchFileException("/x/y")));
        assertEquals("already exists", BatchRunner.describe(new java.nio.file.FileAlreadyExistsException("/x/y")));
        assertEquals("directory not empty", BatchRunner.describe(new java.nio.file.DirectoryNotEmptyException("/x/y")));
        assertEquals("not a directory", BatchRunner.describe(new NotDirectoryException("/x/y")));
        assertEquals("Too many open files", BatchRunner.describe(new FileSystemException("/x/y", null, "Too many open files")));
        assertEquals("FileSystemException", BatchRunner.describe(new FileSystemException("/x/y")));
        assertEquals("Input/output error", BatchRunner.describe(new IOException("Input/output error")));
        assertEquals("IOException", BatchRunner.describe(new IOException()));
    }

    @Test
    void aFailedRomsReasonNamesTheFileOnlyWhenItIsNotTheRom() {
        Path rom = root.resolve("game.sfc");

        assertEquals("access denied", BatchRunner.describe(new AccessDeniedException(rom.toString()), rom));
        assertEquals("access denied: /out/game.1", BatchRunner.describe(new AccessDeniedException("/out/game.1"), rom));
        assertEquals("No space left on device: /out/game.img",
                BatchRunner.describe(new FileSystemException("/out/game.img", null, "No space left on device"), rom));
        assertEquals("FileSystemException", BatchRunner.describe(new FileSystemException(null), rom));
    }

    private List<String> messages() {
        return appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
    }
}
