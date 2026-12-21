package com.substring.docmind.dto.visualizer;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FunctionCallEdgeDto {
    private Long id;
    private Long sourceId;
    private Long targetId;
    private String sourceName;
    private String targetName;
    private String targetClassName;
    private Integer lineNumber;
    private Boolean isResolved;
    private String callType;
}
