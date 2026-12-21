package com.substring.docmind.dto.visualizer;

import com.substring.docmind.entity.visualizer.ProjectStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodeProjectDto {
    private Long id;
    private String name;
    private String description;
    private String originalFileName;
    private Long fileSizeBytes;
    private String languages;
    private ProjectStatus status;
    private Integer totalFiles;
    private Integer totalClasses;
    private Integer totalFunctions;
    private Integer totalCalls;
    private Integer unresolvedCalls;
    private String architectureSummary;
    private LocalDateTime lastAnalyzedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
