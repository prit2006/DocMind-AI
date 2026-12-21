package com.substring.docmind.service.visualizer.analyzer;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisResult {
    private String language;
    @Builder.Default
    private List<ParsedFunction> functions = new ArrayList<>();
    @Builder.Default
    private List<ParsedCall> calls = new ArrayList<>();
    @Builder.Default
    private Set<String> classes = new HashSet<>();
    @Builder.Default
    private Map<String, Integer> fileFunctionCounts = new LinkedHashMap<>();
}
