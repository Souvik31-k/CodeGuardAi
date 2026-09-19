package com.codeguard.backend.orchestration.nodes.securitynode.semgrep;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.codeguard.backend.orchestration.nodes.securitynode.semgrep.dto.SemgrepFindings;
import com.codeguard.backend.orchestration.nodes.securitynode.semgrep.dto.SemgrepReport;
import com.codeguard.backend.orchestration.nodes.securitynode.semgrep.dto.SemgrepResult;
import com.codeguard.backend.orchestration.service.WorkSpaceService;
import com.fasterxml.jackson.databind.ObjectMapper;

@org.springframework.test.context.junit.jupiter.SpringJUnitConfig(classes = {
                com.codeguard.backend.config.AsyncConfig.class,
                com.codeguard.backend.config.JacksonConfig.class,
                com.codeguard.backend.orchestration.nodes.securitynode.semgrep.SemgrepScanner.class,
                com.codeguard.backend.orchestration.service.WorkSpaceService.class
})
public class SemgrepScannerTest {

        private final SemgrepScanner semgrepScanner;
        private final ObjectMapper objectMapper;
        private final WorkSpaceService workSpaceService;

        @Autowired
        public SemgrepScannerTest(SemgrepScanner semgrepScanner, ObjectMapper objectMapper,
                        WorkSpaceService workSpaceService) {
                this.semgrepScanner = semgrepScanner;
                this.objectMapper = objectMapper;
                this.workSpaceService = workSpaceService;
        }

        @Test
        void runSemgremAgainstRepositoryTest() throws Exception {

                Path sourceRepository = Paths.get("C:\\Users\\death\\Desktop\\New folder\\TCSIPA");

                Path workspace = workSpaceService.createWorkSpace();

                try {
                        workSpaceService.copyRepository(sourceRepository, workspace);

                        SemgrepResult result = semgrepScanner.scan(workspace);

                        String stdout = result.getStdout();

                        SemgrepReport report = objectMapper.readValue(stdout, SemgrepReport.class);

                        System.out.println("========== EXIT CODE ==========");
                        System.out.println(result.getExitCode());

                        System.out.println("========== STDOUT ==========");
                        System.out.println(result.getStdout());

                        System.out.println("========== STDERR ==========");
                        System.out.println(result.getStderr());

                        assertNotNull(result);
                        assertNotNull(result.getStdout());
                        assertNotNull(result.getStderr());

                        System.out.println("Semgrep version: " + report.getVersion());

                        System.out.println("Findings: " + report.getResults().size());

                        for (SemgrepFindings finding : report.getResults()) {

                                System.out.println(
                                                "Rule: " + finding.getCheck_id());

                                System.out.println(
                                                "File: " + finding.getPath());

                                System.out.println(
                                                "Line: " + finding.getStart().getLine());

                                System.out.println(
                                                "Message: " + finding.getExtra().getMessage());

                                System.out.println(
                                                "Severity: " + finding.getExtra().getSeverity());
                        }
                } finally {

                        workSpaceService.cleanup(workspace);

                        assertFalse(
                                Files.exists(workspace)
                        );
                }

        }

}
