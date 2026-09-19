package com.codeguard.backend.orchestration.nodes.securitynode.semgrep.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SemgrepReport {

    private String version;
    private List<SemgrepFindings> results;
    private List<Object> errors;
    private SemgrepPaths paths;
    private String engine_requested;
    private List<Object> skipped_rules;
}
