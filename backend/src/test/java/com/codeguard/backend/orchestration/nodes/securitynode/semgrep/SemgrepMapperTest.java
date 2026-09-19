package com.codeguard.backend.orchestration.nodes.securitynode.semgrep;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.codeguard.backend.orchestration.nodes.securitynode.SecurityToolFinding;
import com.codeguard.backend.orchestration.nodes.securitynode.semgrep.dto.SemgrepExtra;
import com.codeguard.backend.orchestration.nodes.securitynode.semgrep.dto.SemgrepFindings;
import com.codeguard.backend.orchestration.nodes.securitynode.semgrep.dto.SemgrepPosition;

class SemgrepMapperTest {

    private final SemgrepMapper mapper = new SemgrepMapper();

    @Test
    void shouldNormalizeSemgrepFinding() throws Exception {

        SemgrepPosition start = new SemgrepPosition();
        start.setLine(3);

        SemgrepExtra extra = new SemgrepExtra();
        extra.setMessage(
                "Password is being printed in the console.");
        extra.setSeverity("ERROR");
        extra.setLines(
                "System.out.println(\"Password: \" + password);");

        SemgrepFindings finding = new SemgrepFindings();
        finding.setCheck_id("hardcoded-password-print");
        finding.setPath("Securitytest.java");
        finding.setStart(start);
        finding.setExtra(extra);

        SecurityToolFinding normalized = mapper
                .convert(List.of(finding))
                .get(0);

        assertEquals(
                "SEMGREP",
                normalized.getTool());

        assertEquals(
                "hardcoded-password-print",
                normalized.getRuleId());

        assertEquals(
                "Securitytest.java",
                normalized.getFilePath());

        assertEquals(
                3,
                normalized.getLineNumber());

        assertEquals(
                "ERROR",
                normalized.getSeverity());
    }
}