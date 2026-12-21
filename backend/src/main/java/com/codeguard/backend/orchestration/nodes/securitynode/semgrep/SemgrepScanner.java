package com.codeguard.backend.orchestration.nodes.securitynode.semgrep;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import com.codeguard.backend.orchestration.nodes.securitynode.semgrep.dto.SemgrepResult;

@Component
public class SemgrepScanner {

    private static final long TIMEOUT_SECONDS = 20;
    private final ExecutorService semgrepExecutor;

    SemgrepScanner(@Qualifier("semgrepExecutor") ExecutorService semgrepExecutor) {
        this.semgrepExecutor = semgrepExecutor;
    }

    public SemgrepResult scan(Path workspace) throws IOException, InterruptedException {

        Process process = startProcess(workspace);

        StringBuilder stdout = new StringBuilder();
        StringBuilder stderr = new StringBuilder();

        Future<?> stdoutFuture = semgrepExecutor.submit(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process
                            .getInputStream(),
                            StandardCharsets.UTF_8))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    stdout.append(line);
                    stdout.append(System.lineSeparator());
                }

            } catch (IOException e) {
                throw new IllegalStateException(
                        "Failed to read Semgrep stdout",
                        e);
            }
        });

        Future<?> stderrFuture = semgrepExecutor.submit(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process
                            .getErrorStream(),
                            StandardCharsets.UTF_8))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    stderr.append(line);
                    stderr.append(System.lineSeparator());
                }

            } catch (IOException e) {
                throw new IllegalStateException(
                        "Failed to read Semgrep stderr",
                        e);
            }
        });

        boolean finished = process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS);

        if (!finished) {

            process.destroy();

            if (process.isAlive()) {
                process.destroyForcibly();
                process.waitFor();
            }

            throw new IllegalStateException(
                    "Semgrep timed out after "
                            + TIMEOUT_SECONDS
                            + " seconds");
        }

        int exitCode = process.waitFor();

        try {

            stdoutFuture.get();
            stderrFuture.get();

            System.out.println(stdout.toString());
            System.out.println(stderr.toString());
            System.out.println(process.exitValue());

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Failed to read Semgrep output",
                    e);
        }

        return new SemgrepResult(
                exitCode,
                stdout.toString(),
                stderr.toString());
    }

    protected Process startProcess(Path workspace) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(
                "semgrep",
                "--config=auto",
                "--json",
                ".");
        builder.directory(workspace.toFile());
        return builder.start();
    }
}
