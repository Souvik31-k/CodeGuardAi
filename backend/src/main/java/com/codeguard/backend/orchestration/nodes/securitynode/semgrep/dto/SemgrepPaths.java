package com.codeguard.backend.orchestration.nodes.securitynode.semgrep.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SemgrepPaths {

    private List<String> scanned;

}
