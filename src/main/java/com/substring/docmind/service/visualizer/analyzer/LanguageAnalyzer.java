package com.substring.docmind.service.visualizer.analyzer;

import java.nio.file.Path;
import java.util.List;

public interface LanguageAnalyzer {

    String getLanguageName();

    boolean supports(Path file);

    AnalysisResult analyze(Path rootDir, List<Path> files);
}
