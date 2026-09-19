package com.codeguard.backend.orchestration.nodes.securitynode.semgrep.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SemgrepResult {

    private int exitCode;
    private String stdout;
    private String stderr;
}
