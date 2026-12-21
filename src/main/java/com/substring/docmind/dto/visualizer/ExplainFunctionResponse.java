package com.substring.docmind.dto.visualizer;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExplainFunctionResponse {
    private Long functionId;
    private String mode;
    private String explanation;
    private boolean cached;
    private int totalTokens;
}
