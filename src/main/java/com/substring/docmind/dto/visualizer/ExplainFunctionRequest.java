package com.substring.docmind.dto.visualizer;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExplainFunctionRequest {
    @Builder.Default
    private String mode = "FUNCTION"; // FUNCTION, CLASS, FLOW, ARCHITECTURE
    private boolean forceRefresh = false;
}
