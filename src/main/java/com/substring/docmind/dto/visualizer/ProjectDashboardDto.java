package com.substring.docmind.dto.visualizer;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectDashboardDto {
    private long totalProjects;
    private long analyzedProjects;
    private long totalFunctions;
    private long totalRelationships;
    private List<CodeProjectDto> projects;
}
