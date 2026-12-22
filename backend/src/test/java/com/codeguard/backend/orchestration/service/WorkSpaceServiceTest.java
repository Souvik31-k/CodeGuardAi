package com.codeguard.backend.orchestration.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class WorkSpaceServiceTest {

    private ExecutorService executor;
    private WorkSpaceService service;

    @BeforeEach
    void setUp() {
        executor = Executors.newFixedThreadPool(2);
        service = new WorkSpaceService(executor);
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
    }

    @Test
    void createAndCleanupWorkSpace() throws IOException {
        Path workSpace = service.createWorkSpace();
        try {
            assertTrue(Files.exists(workSpace), "WorkSpace should exist");
            assertTrue(Files.isDirectory(workSpace));
            assertTrue(workSpace.getFileName()
                    .toString().startsWith("codeguard-review"));
            Files.writeString(workSpace.resolve("temp.txt"), "hello", StandardCharsets.UTF_8);
        } finally {
            service.cleanup(workSpace);
        }
        assertFalse(Files.exists(workSpace), "WorkSpace should be deleted after cleanup");
    }

    @Test
    void shouldCleanupWorkspace(@TempDir Path tempDir) throws IOException {

        Path workSpace = Files.createDirectory(
                tempDir.resolve("test-workspace"));

        Files.writeString(
                workSpace.resolve("test.txt"),
                "Temporary test data");

        service.cleanup(workSpace);

        assertFalse(Files.exists(workSpace));
    }

    @Test
    void shouldHandleNullAndMissingWorkspace() {

        assertDoesNotThrow(() -> service.cleanup(null));

        Path missingPath = Path.of(
                "non-existent-workspace-12345");

        assertDoesNotThrow(() -> service.cleanup(missingPath));
    }

    @Test
    void shouldRejectNullRepositoryUrl(@TempDir Path tempDir) {

        String validSha = "a".repeat(40);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.prepareWorkSpace(
                        null, validSha, tempDir));
    }

    @Test
    void prepareWorkSpaceRejectsInvalidArguments(@TempDir Path tempDir) {
        String validSha = "a".repeat(40);

        assertThrows(IllegalArgumentException.class,
                () -> service.prepareWorkSpace(null, validSha, tempDir));
        assertThrows(IllegalArgumentException.class,
                () -> service.prepareWorkSpace("   ", validSha, tempDir));
        assertThrows(IllegalArgumentException.class,
                () -> service.prepareWorkSpace("https://example.com/repo.git", null, tempDir));
        assertThrows(IllegalArgumentException.class,
                () -> service.prepareWorkSpace("https://example.com/repo.git", "not-a-sha", tempDir));
    }

    // @Test
    // void prepareWorkSpaceClonesAndChecksOutExactCommit(@TempDir Path tempDir)
    // throws Exception {
    // Path originRepo = tempDir.resolve("origin-repo");
    // Files.createDirectories(originRepo);

    // runGit(originRepo, "init");
    // runGit(originRepo, "config", "user.email", "test@codeguard.local");
    // runGit(originRepo, "config", "user.name", "CodeGuard Test");

    // Files.writeString(originRepo.resolve("Sample.java"), "class Sample {}\n",
    // StandardCharsets.UTF_8);
    // runGit(originRepo, "add", "Sample.java");
    // runGit(originRepo, "commit", "-m", "Initial commit");

    // String headSha = runGit(originRepo, "rev-parse", "HEAD").trim();

    // Path workSpace = service.createWorkSpace();
    // try {
    // Path prepared = service.prepareWorkSpace(originRepo.toString(), headSha,
    // workSpace);
    // assertEquals(workSpace, prepared);
    // assertTrue(Files.exists(workSpace.resolve("Sample.java")));
    // assertEquals("class Sample {}",
    // Files.readString(workSpace.resolve("Sample.java"),
    // StandardCharsets.UTF_8).trim());
    // } finally {
    // service.cleanup(workSpace);
    // assertFalse(Files.exists(workSpace));
    // }
    // }

    @Test
    void shouldRejectInvalidHeadSha(@TempDir Path tempDir) {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.prepareWorkSpace(
                        "https://github.com/user/repo.git",
                        "invalid-sha",
                        tempDir));
    }

    @Test
    void shouldRejectRepositoryUrlWithCredentials(@TempDir Path tempDir) {

        String validSha = "a".repeat(40);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.prepareWorkSpace(
                        "https://user:password@github.com/user/repo.git",
                        validSha,
                        tempDir));
    }

    private static String runGit(Path dir, String... args) throws Exception {
        String[] command = new String[args.length + 1];
        command[0] = "git";
        System.arraycopy(args, 0, command, 1, args.length);

        ProcessBuilder pb = new ProcessBuilder(command);
        pb.directory(dir.toFile());
        pb.redirectErrorStream(true);
        Process process = pb.start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        int exit = process.waitFor();
        if (exit != 0) {
            throw new IllegalStateException("Git command failed (" + exit + "): " + output);
        }
        return output;
    }
}
