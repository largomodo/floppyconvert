package com.largomodo.floppyconvert.core;

import com.largomodo.floppyconvert.core.workspace.CleanupException;
import com.largomodo.floppyconvert.format.CopierFormat;
import com.largomodo.floppyconvert.util.GameDoctorSet;
import com.largomodo.floppyconvert.util.SnesRomMatcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileSystemException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Converts every ROM under a directory tree concurrently, mirroring the input
 * directory structure under the output root.
 * <p>
 * Fail-soft: a ROM that fails is logged and counted, and the remaining ROMs are
 * still processed. A directory that cannot be read is logged and skipped the same
 * way; only an unreadable input root stops the batch. The caller decides what a
 * non-clean {@link Result} means.
 * <p>
 * Concurrency: fixed pool of one thread per CPU core, a bounded queue
 * (2 * cores) so a large library does not pile up queued tasks, and
 * CallerRunsPolicy so the submitting thread converts a ROM itself when the queue
 * is full. Each ROM gets its own workspace (UUID suffix), so tasks share no
 * mutable state.
 */
public class BatchRunner {

    private static final Logger log = LoggerFactory.getLogger(BatchRunner.class);

    private final RomProcessor processor;
    private final FailureClassifier classifier;

    public BatchRunner(RomProcessor processor) {
        this(processor, FailureClassifier.ALWAYS_OTHER);
    }

    // Injected because core cannot import snes exception types; the single-argument constructor above keeps
    // callers without domain knowledge on OTHER.
    public BatchRunner(RomProcessor processor, FailureClassifier classifier) {
        this.processor = processor;
        this.classifier = classifier;
    }

    /**
     * Outcome of a batch run.
     *
     * @param succeeded         ROMs converted
     * @param failed            ROMs that failed to convert
     * @param traversalComplete false when part of the input tree could not be read,
     *                          in which case some ROMs may never have been attempted
     */
    public record Result(int succeeded, int failed, boolean traversalComplete) {
        public boolean isClean() {
            return failed == 0 && traversalComplete;
        }
    }

    public Result run(Path givenRoot, Path outputRoot, CopierFormat format) {
        // The ROM list is collected before any task is submitted, so images written
        // during the run (output may live inside the input tree) are never walked, and
        // what could not be read is reported before the conversions start.
        Path inputRoot;
        RomCollector collector;
        try {
            // The walk does not follow links, so an input root that is itself a link is resolved first
            inputRoot = givenRoot.toRealPath();
            collector = new RomCollector(inputRoot);
            Files.walkFileTree(inputRoot, collector);
        } catch (IOException e) {
            return rootFailure(e);
        }

        ExecutorService executor = createExecutor();
        registerShutdownHook(executor);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        ConversionObserver observer = createObserver(inputRoot, successCount, failCount);
        try {
            for (Path romPath : collector.roms) {
                submit(executor, romPath, inputRoot, outputRoot, observer, format);
            }
        } finally {
            try {
                awaitCompletion(executor);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        boolean traversalComplete = collector.skipped() == 0;
        Result result = new Result(successCount.get(), failCount.get(), traversalComplete);
        if (traversalComplete) {
            log.info("Batch complete: {} successful, {} failed", result.succeeded(), result.failed());
        } else {
            log.error("Batch incomplete: {} successful, {} failed, {} skipped (could not be read)",
                    result.succeeded(), result.failed(), collector.skipped());
        }
        return result;
    }

    private static Result rootFailure(IOException e) {
        log.error("ERROR: Cannot traverse input directory: {}", describe(e));
        log.error("Batch incomplete: input directory could not be read");
        return new Result(0, 0, false);
    }

    private static ExecutorService createExecutor() {
        int coreCount = Runtime.getRuntime().availableProcessors();
        return new ThreadPoolExecutor(
                coreCount,
                coreCount,
                0L,
                TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(2 * coreCount),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }

    /**
     * On SIGINT, stop accepting work and give running conversions time to finish
     * so their workspaces are cleaned up.
     */
    private static void registerShutdownHook(ExecutorService executor) {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (!executor.isShutdown()) {
                log.info("Interrupt received, shutting down gracefully...");
                executor.shutdown();
                try {
                    if (!executor.awaitTermination(5, TimeUnit.MINUTES)) {
                        executor.shutdownNow();
                    }
                } catch (InterruptedException e) {
                    executor.shutdownNow();
                }
            }
        }));
    }

    private static void awaitCompletion(ExecutorService executor) throws InterruptedException {
        executor.shutdown();
        if (!executor.awaitTermination(5, TimeUnit.MINUTES)) {
            executor.shutdownNow();
        }
    }

    /**
     * Collects the ROM files of a tree. What cannot be read is logged as SKIPPED and counted, and the walk
     * goes on; only the root itself failing to open ends it. Symbolic links to directories are not followed.
     */
    static final class RomCollector extends SimpleFileVisitor<Path> {

        private final Path inputRoot;
        private final Set<Path> skippedPaths = new HashSet<>();
        final List<Path> roms = new ArrayList<>();

        RomCollector(Path inputRoot) {
            this.inputRoot = inputRoot;
        }

        int skipped() {
            return skippedPaths.size();
        }

        @Override
        public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
            // isRom follows a link to a file, which the attributes given here do not. A later part of a split
            // Game Doctor set is converted with its first part, not on its own.
            if (SnesRomMatcher.isRom(file) && !GameDoctorSet.isLaterPart(file)) {
                roms.add(file);
            }
            return FileVisitResult.CONTINUE;
        }

        // Called for a directory that cannot be opened and for an entry whose attributes cannot be read
        @Override
        public FileVisitResult visitFileFailed(Path path, IOException e) throws IOException {
            if (path.equals(inputRoot)) {
                throw e;
            }
            // In a directory that can be listed but not entered every entry fails: report the directory, once
            Path parent = path.getParent();
            skip(parent != null && !Files.isExecutable(parent) ? parent : path, e);
            return FileVisitResult.CONTINUE;
        }

        // A directory whose listing broke off part way
        @Override
        public FileVisitResult postVisitDirectory(Path dir, IOException e) {
            if (e != null) {
                skip(dir, e);
            }
            return FileVisitResult.CONTINUE;
        }

        private void skip(Path path, IOException e) {
            if (!skippedPaths.add(path)) {
                return;
            }
            String shown = path.equals(inputRoot) ? "." : inputRoot.relativize(path).toString();
            // Same shape as a FAILED line, so failures.log can be filtered with a plain grep
            log.error("SKIPPED: {} - cannot read - {}", shown, describe(e));
        }
    }

    // For a failed ROM: the reason, and the file it is about when that is not the ROM itself (an output path)
    static String describe(FileSystemException e, Path rom) {
        String file = e.getFile();
        return file == null || Path.of(file).equals(rom) ? describe(e) : describe(e) + ": " + file;
    }

    // A file system exception's message is only the path; what went wrong is in its kind or its reason
    static String describe(IOException e) {
        if (e instanceof AccessDeniedException) {
            return "access denied";
        }
        if (e instanceof NoSuchFileException) {
            return "does not exist";
        }
        if (e instanceof FileAlreadyExistsException) {
            return "already exists";
        }
        if (e instanceof DirectoryNotEmptyException) {
            return "directory not empty";
        }
        if (e instanceof NotDirectoryException) {
            return "not a directory";
        }
        if (e instanceof FileSystemException fse) {
            return fse.getReason() != null ? fse.getReason() : fse.getClass().getSimpleName();
        }
        return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
    }

    private ConversionObserver createObserver(Path inputRoot, AtomicInteger successCount,
                                              AtomicInteger failCount) {
        return new ConversionObserver() {
            @Override
            public void onSuccess(Path rom, int diskCount) {
                successCount.incrementAndGet();
            }

            @Override
            public void onFailure(Path rom, Exception e) {
                failCount.incrementAndGet();
                // The category token sits between path and message so failures.log can be grouped with grep or cut
                String message = e instanceof FileSystemException fse ? describe(fse, rom) : e.getMessage();
                log.error("FAILED: {} - {} - {}", inputRoot.relativize(rom), classifier.classify(e), message);
            }
        };
    }

    private void submit(ExecutorService executor, Path romPath, Path inputRoot, Path outputRoot,
                        ConversionObserver observer, CopierFormat format) {
        executor.submit(() -> {
            try {
                MDC.put("rom", romPath.getFileName().toString());
                String uniqueSuffix = UUID.randomUUID().toString();
                Path relativePath = inputRoot.relativize(romPath.getParent());
                Path targetBaseDir = outputRoot.resolve(relativePath);
                Files.createDirectories(targetBaseDir);

                observer.onStart(romPath);
                int diskCount = processor.processRom(
                        romPath.toFile(),
                        targetBaseDir,
                        uniqueSuffix,
                        format,
                        false
                );
                observer.onSuccess(romPath, diskCount);
            } catch (CleanupException e) {
                // Logged with the exception so the suppressed cleanup failures reach the log file
                log.error("Cleanup failed for {}", romPath, e);
                observer.onFailure(romPath, e);
            } catch (Exception e) {
                observer.onFailure(romPath, e);
            } finally {
                MDC.clear();
            }
            return null;
        });
    }
}
