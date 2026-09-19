package com.codeguard.backend.orchestration.nodes.securitynode.semgrep.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SemgrepFindings {

    private String check_id;
    private String path;
    private SemgrepPosition start;
    private SemgrepPosition end;
    private SemgrepExtra extra;

}
