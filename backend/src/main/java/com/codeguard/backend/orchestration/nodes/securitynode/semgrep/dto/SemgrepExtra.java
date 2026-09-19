package com.codeguard.backend.orchestration.nodes.securitynode.semgrep.dto;

import java.util.Map;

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

public class SemgrepExtra {
    private String message;
    private Map<String, Object> metadata;
    private String severity;
    private String fingerprint;
    private String lines;
    private String validation_state;
    private String engine_kind;
}
