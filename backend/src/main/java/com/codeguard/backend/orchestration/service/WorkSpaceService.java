package com.codeguard.backend.orchestration.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class WorkSpaceService {

    private static final String WORKSPACE_PREFIX = "codeguard-review";
    private static final long GIT_TIMEOUT_SEC = 60;
    private static final long STREAM_TIMEOUT_SEC = 10;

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

    /**
     * Prepares the workspace for a Pull Request review.
     *
     * 1. Validates the repository URL.
     * 2. Validates the requested HEAD SHA.
     * 3. Clones the repository without checking out a branch.
     * 4. Fetches the exact HEAD commit.
     * 5. Checks out that commit in detached HEAD mode.
     * 6. Verifies that the checked-out SHA matches the requested SHA.
     *
     * If preparation fails, the workspace is cleaned up.
     */
    public Path prepareWorkSpace(
            String repositoryUrl,
            String headSha,
            Path workSpace) {

        boolean success = false;

        try {

            if (workSpace == null) {
                throw new IllegalArgumentException(
                        "WorkSpace path cannot be null");
            }

            if (!Files.isDirectory(workSpace)) {
                throw new IllegalArgumentException(
                        "Workspace directory does not exist.");
            }

            String validatedRepositoryUrl = validateRepositoryUrl(repositoryUrl);

            validateHeadSha(headSha);

            cloneRepository(validatedRepositoryUrl, workSpace);

            fetchHeadCommit(workSpace, headSha);

            checkoutCommit(workSpace, headSha);

            verifyCheckout(workSpace, headSha);

            success = true;

            log.info(
                    "Workspace successfully prepared for commit {}",
                    headSha);

            return workSpace;

        } catch (IOException | InterruptedException e) {

            Thread.currentThread().interrupt();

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
                workSpace.toAbsolutePath().toString());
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

    private String validateRepositoryUrl(String repositoryUrl) {

        if (repositoryUrl == null
                || repositoryUrl.isBlank()) {

            throw new IllegalArgumentException(
                    "Invalid Repository Url");
        }

        String url = repositoryUrl.trim();

        // Reject option-like input.
        if (url.startsWith("-")) {

            throw new IllegalArgumentException(
                    "Repository URL cannot start with '-'.");
        }

        URI uri;

        try {

            uri = new URI(url);
        } catch (URISyntaxException e) {

            throw new IllegalArgumentException(
                    "Invalid repository URL.", e);
        }

        // Only Https is supported
        if (!"https".equalsIgnoreCase(uri.getScheme())) {

            throw new IllegalArgumentException("Only Https repository URLs are allowed.");
        }

        // Validate hostname.
        if (uri.getHost() == null || uri.getHost().isBlank()) {

            throw new IllegalArgumentException("Repository Url must contain a valid hostname.");

        }

        // Currently support only github

        if (!"github.com".equalsIgnoreCase(uri.getHost())) {

            throw new IllegalArgumentException(
                    "Repository must be hosted on github.com");
        }

        if (uri.getRawUserInfo() != null) {

            throw new IllegalArgumentException("Repository URL must not contain embedded credentials.");
        }

        // Reject custom ports
        if (uri.getPort() != -1) {

            throw new IllegalArgumentException(
                    "Custom ports are not allowed in repository URLs.");
        }

        // Reject query parameters and fragments.
        if (uri.getRawQuery() != null || uri.getRawFragment() != null) {

            throw new IllegalArgumentException(
                    "Repository URL cannot contain query parameters or fragments.");
        }

        String repositoryPath = uri.getPath();

        if (repositoryPath == null
                || repositoryPath.isBlank()
                || !repositoryPath.matches(
                        "^/[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+(?:\\.git)?/?$")) {

            throw new IllegalArgumentException(
                    "Repository URL must contain a repository path.");
        }

        return url;
    }

    private void validateHeadSha(String headSha) {

        if (headSha == null
                || !headSha.matches(
                        "^[0-9a-fA-F]{40}$")) {

            throw new IllegalArgumentException(
                    "Invalid Git Commit Sha.");
        }
    }

    private String runGitCommand(
            Path workDirectory,
            String... command) throws IOException, InterruptedException {

        ProcessBuilder builder = new ProcessBuilder(command);

        builder.directory(workDirectory.toFile());

        Process process = builder.start();

        Future<String> stdoutFuture = null;
        Future<String> stderrFuture = null;

        try {

            // Consume stdout and stderr concurrently.
            stdoutFuture = workSpaceExecutor.submit(
                    () -> readStream(process.getInputStream()));

            stderrFuture = workSpaceExecutor.submit(
                    () -> readStream(process.getErrorStream()));

            boolean finished = process.waitFor(
                    GIT_TIMEOUT_SEC,
                    TimeUnit.SECONDS);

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

            // Wait for both stream readers to finish.
            String stdout = awaitOutput(stdoutFuture, "stdout");

            String stderr = awaitOutput(stderrFuture, "stderr");

            if (exitValue != 0) {

                throw new IllegalStateException(
                        "Git command failed with exit code "
                                + exitValue
                                + "\nCommand: "
                                + String.join(" ", command)
                                + "\nSTDERR:\n"
                                + stderr);
            }

            return stdout;

        } catch (InterruptedException e) {

            process.destroyForcibly();

            throw e;

        } finally {

            // Make sure no Git process is left running.
            if (process.isAlive()) {

                process.destroyForcibly();
            }

            if (stdoutFuture != null) {
                stdoutFuture.cancel(true);
            }

            if (stderrFuture != null) {
                stderrFuture.cancel(true);
            }
        }
    }

    /**
     * Reads an input stream completely.
     */
    private String readStream(
            InputStream inputStream) throws IOException {

        StringBuilder output = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        inputStream,
                        StandardCharsets.UTF_8))) {

            String line;

            while ((line = reader.readLine()) != null) {

                output.append(line)
                        .append(System.lineSeparator());
            }
        }

        return output.toString();
    }

    /**
     * Verifies that Git checked out the exact requested commit.
     */

    private void verifyCheckout(
            Path workSpace,
            String expectedHeadSha) throws IOException, InterruptedException {

        String actualHeadSha = runGitCommand(
                workSpace,
                "git",
                "rev-parse",
                "HEAD").trim();

        if (!actualHeadSha.equalsIgnoreCase(expectedHeadSha)) {

            throw new IllegalStateException(
                    "Checked-out commit does not match requested HEAD SHA.");

        }

    }

    /**
     * Reads the completed output from an asynchronous stream reader.
     */
    private String awaitOutput(
            Future<String> future,
            String streamName) throws IOException, InterruptedException {

        try {

            return future.get(
                    STREAM_TIMEOUT_SEC,
                    TimeUnit.SECONDS);

        } catch (ExecutionException e) {

            throw new IOException(
                    "Failed while reading Git " + streamName,
                    e.getCause());

        } catch (TimeoutException e) {

            throw new IOException(
                    "Timed out while reading Git " + streamName,
                    e);
        }
    }
}
