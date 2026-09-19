package com.codeguard.backend.orchestration.nodes.securitynode.semgrep;

import java.util.List;

import org.springframework.stereotype.Component;

import com.codeguard.backend.orchestration.nodes.securitynode.SecurityToolFinding;
import com.codeguard.backend.orchestration.nodes.securitynode.semgrep.dto.SemgrepFindings;

@Component
public class SemgrepMapper {

    public SecurityToolFinding convertToSecurityToolFinding(SemgrepFindings result) {
        return new SecurityToolFinding(
                "SEMGREP",
                result.getCheck_id(),
                result.getCheck_id(),
                result.getExtra().getMessage(),
                result.getPath(),
                result.getStart().getLine(),
                result.getExtra().getSeverity(),
                result.getExtra().getLines());
    }

    public List<SecurityToolFinding> convert(List<SemgrepFindings> results) {

        return results.stream()
                .map((result) -> convertToSecurityToolFinding(result))
                .toList();
    }
}
