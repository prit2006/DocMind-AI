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
public class ProjectGraphDto {
    private CodeProjectDto project;
    private List<CodeFunctionDto> nodes;
    private List<FunctionCallEdgeDto> edges;
    private List<String> availableLanguages;
    private List<String> availableClasses;
    private List<String> availableFiles;
    private List<String> availablePackages;
}
