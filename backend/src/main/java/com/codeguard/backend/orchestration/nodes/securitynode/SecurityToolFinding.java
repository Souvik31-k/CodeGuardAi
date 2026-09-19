package com.codeguard.backend.orchestration.nodes.securitynode;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SecurityToolFinding {

    private String tool;
    private String ruleId;
    private String title;
    private String description;
    private String filePath;
    private Integer lineNumber;
    private String severity;
    private String evidence;
}
