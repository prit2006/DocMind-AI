package com.substring.docmind.service.visualizer.analyzer;

import com.substring.docmind.entity.visualizer.ComponentType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParsedFunction {
    private String name;
    private String signature;
    private String className;
    private String packageName;
    private String filePath;
    private String language;
    private int lineNumber;
    private int endLineNumber;
    private ComponentType componentType;
    private String sourceSnippet;
}
