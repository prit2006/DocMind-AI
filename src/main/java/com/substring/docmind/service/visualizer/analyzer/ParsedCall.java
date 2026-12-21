package com.substring.docmind.service.visualizer.analyzer;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParsedCall {
    private String callerSignature;
    private String callerFilePath;
    private String calleeName;
    private String targetClassName;
    private String targetSignature;
    private int lineNumber;
    private String callType;
}
