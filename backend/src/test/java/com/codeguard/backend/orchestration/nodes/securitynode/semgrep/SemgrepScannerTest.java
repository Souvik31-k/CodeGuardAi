package com.codeguard.backend.orchestration.nodes.securitynode.semgrep;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.codeguard.backend.orchestration.nodes.securitynode.semgrep.dto.SemgrepReport;
import com.codeguard.backend.orchestration.nodes.securitynode.semgrep.dto.SemgrepResult;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

public class SemgrepScannerTest {

    private ExecutorService executor;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        executor = Executors.newFixedThreadPool(2);
        objectMapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
    }

    @Test
    void scanCapturesStdoutStderrAndExitCode(@TempDir Path workspace) throws Exception {
        String sampleJson = """
                {
                  "version": "1.90.0",
                  "results": [
                    {
                      "check_id": "java.lang.security.audit.sql-injection",
                      "path": "Sample.java",
                      "start": { "line": 12 },
                      "extra": { "message": "Possible SQL injection", "severity": "ERROR" }
                    }
                  ]
                }
                """;

        Process mockProcess = mock(Process.class);
        when(mockProcess.getInputStream()).thenReturn(streamOf(sampleJson));
        when(mockProcess.getErrorStream()).thenReturn(streamOf(""));
        when(mockProcess.waitFor(20L, TimeUnit.SECONDS)).thenReturn(true);
        when(mockProcess.waitFor()).thenReturn(0);
        when(mockProcess.exitValue()).thenReturn(0);

        SemgrepScanner scanner = new SemgrepScanner(executor) {
            @Override
            protected Process startProcess(Path ws) throws IOException {
                assertEquals(workspace, ws);
                return mockProcess;
            }
        };

        SemgrepResult result = scanner.scan(workspace);

        assertNotNull(result);
        assertEquals(0, result.getExitCode());
        assertEquals("", result.getStderr());

        SemgrepReport report = objectMapper.readValue(result.getStdout(), SemgrepReport.class);
        assertEquals("1.90.0", report.getVersion());
        assertEquals(1, report.getResults().size());
        assertEquals("java.lang.security.audit.sql-injection", report.getResults().get(0).getCheck_id());
        assertEquals(12, report.getResults().get(0).getStart().getLine());
        assertEquals("ERROR", report.getResults().get(0).getExtra().getSeverity());
    }

    @Test
    void scanThrowsAndDestroysProcessOnTimeout(@TempDir Path workspace) throws Exception {
        Process mockProcess = mock(Process.class);
        when(mockProcess.getInputStream()).thenReturn(streamOf(""));
        when(mockProcess.getErrorStream()).thenReturn(streamOf(""));
        when(mockProcess.waitFor(20L, TimeUnit.SECONDS)).thenReturn(false);
        when(mockProcess.isAlive()).thenReturn(true);

        SemgrepScanner scanner = new SemgrepScanner(executor) {
            @Override
            protected Process startProcess(Path ws) {
                return mockProcess;
            }
        };

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> scanner.scan(workspace));
        assertTrue(ex.getMessage().contains("timed out"));
        verify(mockProcess).destroy();
        verify(mockProcess).destroyForcibly();
    }

    private static InputStream streamOf(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }
}
