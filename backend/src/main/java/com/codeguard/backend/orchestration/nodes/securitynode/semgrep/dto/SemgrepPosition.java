package com.codeguard.backend.orchestration.nodes.securitynode.semgrep.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SemgrepPosition {
    private Integer line;
    private Integer col;
    private Long offset;
}
