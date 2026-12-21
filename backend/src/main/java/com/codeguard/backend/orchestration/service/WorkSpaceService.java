package com.codeguard.backend.orchestration.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class WorkSpaceService {

    private static final String WORKSPACE_PREFIX = "codeguard-review";
    private static final long GIT_TIMEOUT_SEC = 60;

    private final ExecutorService workSpaceExecutor;

    public WorkSpaceService(@Qualifier("workSpaceExecutor") ExecutorService workSpaceExecutor) {
        this.workSpaceExecutor = workSpaceExecutor;
    }

    /***
     * Creates a new isolated temporay workspace
     */
    public Path createWorkSpace() throws IOException {
        return Files.createTempDirectory(WORKSPACE_PREFIX);
    }

    /***
     * Clones the Pull Request Repository
     * Fetch exact Head Sha
     * Copy the exact Sha into the temporary folder
     */
    public Path prepareWorkSpace(
            String repositoryUrl,
            String headSha,
            Path workSpace) {

        validateRepositoryUrl(repositoryUrl);

        validateHeadSha(headSha);

        boolean success = false;

        try {

            cloneRepository(repositoryUrl, workSpace);

            fetchHeadCommit(workSpace, headSha);

            checkoutCommit(workSpace, headSha);

            success = true;

            return workSpace;
        } catch (IOException | InterruptedException e) {

            throw new IllegalStateException(
                    "Failed to clone repository from the Pull Request Sha",
                    e);

        } finally {

            if (!success) {

                cleanup(workSpace);
            }
        }
    }

    /**
     * Delete the entire workspace
     * 
     * Clean up should be done to avoid clogging the server storage
     */

    public void cleanup(Path workspace) {

        if (workspace == null || !Files.exists(workspace)) {
            return;
        }

        try (Stream<Path> paths = Files.walk(workspace)) {

            paths.sorted((a, b) -> b.getNameCount() - a.getNameCount())
                    .forEach(path -> {

                        try {
                            path.toFile().setWritable(true);
                            Files.deleteIfExists(path);
                        } catch (Exception e) {
                            log.warn("Failed to delete workspace path: {}", path, e);
                        }

                    });
        } catch (IOException e) {
            log.warn("Failed to walk workspace directory for cleanup: {}", workspace, e);
        }
    }

    private void cloneRepository(String repositoryUrl, Path workSpace) throws IOException, InterruptedException {

        runGitCommand(
                workSpace.getParent(),
                "git",
                "clone",
                "--no-checkout",
                repositoryUrl,
                workSpace.toString());
    }

    private void fetchHeadCommit(Path workSpace, String headSha) throws IOException, InterruptedException {

        runGitCommand(
                workSpace,
                "git",
                "fetch",
                "origin",
                headSha,
                "--depth",
                "1");
    }

    private void checkoutCommit(Path workSpace, String headSha) throws IOException, InterruptedException {
        runGitCommand(
                workSpace,
                "git",
                "checkout",
                "--detach",
                headSha);
    }

    private void validateRepositoryUrl(String repositoryUrl) {

        if (repositoryUrl == null
                || repositoryUrl.isBlank()) {

            throw new IllegalArgumentException(
                    "Invalid Repository Url");
        }
    }

    private void validateHeadSha(String headSha) {

        if (headSha == null
                || !headSha.matches(
                        "^[0-9a-fA-F]{40}$")) {

            throw new IllegalArgumentException(
                    "Invalid Git Commit Sha.");
        }
    }

    private void runGitCommand(
            Path workDirectory,
            String... command) throws IOException, InterruptedException {

        StringBuilder stdout = new StringBuilder();
        StringBuilder stderr = new StringBuilder();

        ProcessBuilder builder = new ProcessBuilder(command);

        builder.directory(workDirectory.toFile());

        Process process = builder.start();

        Future<?> stdoutFuture = workSpaceExecutor.submit(() -> readStream(process.getInputStream(), stdout));

        Future<?> stderrFuture = workSpaceExecutor.submit(() -> readStream(process.getErrorStream(), stderr));

        boolean finished = process.waitFor(GIT_TIMEOUT_SEC, TimeUnit.SECONDS);

        if (!finished) {

            process.destroy();

            if (!process.waitFor(2, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                process.waitFor();
            }

            throw new IllegalStateException(
                    "Git command timed out: "
                            + String.join(" ", command));
        }

        int exitValue = process.exitValue();

        try {

            stdoutFuture.get();
            stderrFuture.get();

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Failed while reading Git output",
                    e);

        }

        if (exitValue != 0) {

            throw new IllegalStateException(
                    "Git command failed with exit code "
                            + exitValue
                            + "\nCommand: "
                            + String.join(" ", command)
                            + "\nSTDERR:\n"
                            + stderr);
        }

    }

    private void readStream(
            InputStream inputStream,
            StringBuilder output) {

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        inputStream,
                        StandardCharsets.UTF_8))) {

            String line;

            while ((line = reader.readLine()) != null) {

                output.append(line)
                        .append(System.lineSeparator());
            }

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to read Git process Output",
                    e);
        }
    }
}
