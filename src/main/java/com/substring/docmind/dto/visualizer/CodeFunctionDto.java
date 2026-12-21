package com.substring.docmind.dto.visualizer;

import com.substring.docmind.entity.visualizer.ComponentType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodeFunctionDto {
    private Long id;
    private String name;
    private String signature;
    private String className;
    private String packageName;
    private String filePath;
    private String language;
    private Integer lineNumber;
    private Integer endLineNumber;
    private ComponentType componentType;
    private Integer incomingCount;
    private Integer outgoingCount;
    private String sourceSnippet;
    private String cachedExplanation;
    private LocalDateTime explanationUpdatedAt;
}
