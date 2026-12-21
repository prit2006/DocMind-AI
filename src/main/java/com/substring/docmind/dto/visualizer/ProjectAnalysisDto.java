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
public class ProjectAnalysisDto {
    private Long id;
    private Long projectId;
    private ProjectStatus status;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private Long durationMs;
    private Integer totalFiles;
    private Integer totalClasses;
    private Integer totalFunctions;
    private Integer totalCalls;
    private Integer unresolvedCalls;
    private String errorMessage;
    private String fileStatsJson;
}
