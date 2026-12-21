package com.substring.docmind.service.visualizer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.substring.docmind.dto.visualizer.*;
import com.substring.docmind.entity.User;
import com.substring.docmind.entity.visualizer.*;
import com.substring.docmind.exception.ResourceNotFoundException;
import com.substring.docmind.repository.visualizer.*;
import com.substring.docmind.service.visualizer.analyzer.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectAnalysisService {

    private final CodeProjectRepository projectRepository;
    private final ProjectAnalysisRepository analysisRepository;
    private final CodeFunctionRepository functionRepository;
    private final FunctionCallRepository callRepository;
    private final ProjectAnalysisActivityRepository activityRepository;
    private final ProjectManagementService projectManagementService;
    private final ProjectStorageService storageService;
    private final List<LanguageAnalyzer> analyzers;
    private final ObjectMapper objectMapper;

    @Transactional
    public ProjectAnalysisDto analyzeProject(Long projectId, String username) {
        User user = projectManagementService.getUserByUsername(username);
        CodeProject project = projectRepository.findByIdAndUserId(projectId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found or access denied"));

        long startMs = System.currentTimeMillis();
        LocalDateTime startedAt = LocalDateTime.now();
        project.setStatus(ProjectStatus.ANALYZING);
        projectRepository.save(project);

        ProjectAnalysis analysis = ProjectAnalysis.builder()
                .project(project)
                .status(ProjectStatus.ANALYZING)
                .startedAt(startedAt)
                .build();
        analysis = analysisRepository.save(analysis);

        try {
            Path rootDir = Paths.get(project.getStoragePath());
            if (!Files.exists(rootDir)) {
                throw new IllegalStateException("Project source directory not found on disk. Please re-upload the ZIP.");
            }

            List<Path> allSourceFiles = collectSourceFiles(rootDir);
            List<ParsedFunction> allParsedFunctions = new ArrayList<>();
            List<ParsedCall> allParsedCalls = new ArrayList<>();
            Set<String> allClasses = new LinkedHashSet<>();
            Set<String> detectedLanguages = new LinkedHashSet<>();
            Map<String, Integer> fileStats = new LinkedHashMap<>();

            for (LanguageAnalyzer analyzer : analyzers) {
                List<Path> matchingFiles = allSourceFiles.stream()
                        .filter(analyzer::supports)
                        .toList();
                if (matchingFiles.isEmpty()) {
                    continue;
                }
                AnalysisResult res = analyzer.analyze(rootDir, matchingFiles);
                allParsedFunctions.addAll(res.getFunctions());
                allParsedCalls.addAll(res.getCalls());
                allClasses.addAll(res.getClasses());
                fileStats.putAll(res.getFileFunctionCounts());
                res.getFunctions().stream()
                        .map(ParsedFunction::getLanguage)
                        .forEach(detectedLanguages::add);
            }

            // Clear previous graph data for re-analysis
            callRepository.deleteByProjectId(project.getId());
            functionRepository.deleteByProjectId(project.getId());
            functionRepository.flush();

            // Persist functions
            List<CodeFunction> savedFunctions = new ArrayList<>();
            Map<String, CodeFunction> bySignature = new HashMap<>();
            Map<String, List<CodeFunction>> byClassAndName = new HashMap<>();
            Map<String, List<CodeFunction>> byName = new HashMap<>();

            for (ParsedFunction pf : allParsedFunctions) {
                CodeFunction fn = CodeFunction.builder()
                        .project(project)
                        .name(pf.getName())
                        .signature(pf.getSignature())
                        .className(pf.getClassName())
                        .packageName(pf.getPackageName())
                        .filePath(pf.getFilePath())
                        .language(pf.getLanguage())
                        .lineNumber(pf.getLineNumber())
                        .endLineNumber(pf.getEndLineNumber())
                        .componentType(pf.getComponentType() != null ? pf.getComponentType() : ComponentType.OTHER)
                        .sourceSnippet(pf.getSourceSnippet())
                        .build();
                savedFunctions.add(fn);
            }
            savedFunctions = functionRepository.saveAll(savedFunctions);

            for (CodeFunction fn : savedFunctions) {
                bySignature.putIfAbsent(fn.getSignature(), fn);
                String clsKey = (fn.getClassName() != null ? fn.getClassName() : "") + "." + fn.getName();
                byClassAndName.computeIfAbsent(clsKey, k -> new ArrayList<>()).add(fn);
                byName.computeIfAbsent(fn.getName(), k -> new ArrayList<>()).add(fn);
            }

            // Resolve and persist calls (deduplicated per caller->callee/calleeName)
            List<FunctionCall> callsToSave = new ArrayList<>();
            Set<String> seenEdges = new HashSet<>();
            int unresolvedCount = 0;

            for (ParsedCall pc : allParsedCalls) {
                CodeFunction caller = bySignature.get(pc.getCallerSignature());
                if (caller == null) {
                    continue;
                }

                CodeFunction callee = resolveCallee(pc, bySignature, byClassAndName, byName);
                String edgeKey = caller.getId() + "->" + (callee != null ? callee.getId() : pc.getCalleeName());
                if (!seenEdges.add(edgeKey)) {
                    continue;
                }

                boolean isResolved = callee != null;
                if (!isResolved) {
                    unresolvedCount++;
                } else {
                    caller.setOutgoingCount(caller.getOutgoingCount() + 1);
                    callee.setIncomingCount(callee.getIncomingCount() + 1);
                }

                callsToSave.add(FunctionCall.builder()
                        .project(project)
                        .caller(caller)
                        .callee(callee)
                        .calleeName(pc.getCalleeName())
                        .targetClassName(pc.getTargetClassName())
                        .lineNumber(pc.getLineNumber())
                        .isResolved(isResolved)
                        .callType(pc.getCallType() != null ? pc.getCallType() : "DIRECT")
                        .build());
            }

            callRepository.saveAll(callsToSave);
            functionRepository.saveAll(savedFunctions);

            long durationMs = System.currentTimeMillis() - startMs;
            LocalDateTime completedAt = LocalDateTime.now();

            project.setStatus(ProjectStatus.ANALYZED);
            project.setLanguages(String.join(", ", detectedLanguages));
            project.setTotalFiles(fileStats.size());
            project.setTotalClasses(allClasses.size());
            project.setTotalFunctions(savedFunctions.size());
            project.setTotalCalls(callsToSave.size());
            project.setUnresolvedCalls(unresolvedCount);
            project.setLastAnalyzedAt(completedAt);
            projectRepository.save(project);

            analysis.setStatus(ProjectStatus.ANALYZED);
            analysis.setCompletedAt(completedAt);
            analysis.setDurationMs(durationMs);
            analysis.setTotalFiles(fileStats.size());
            analysis.setTotalClasses(allClasses.size());
            analysis.setTotalFunctions(savedFunctions.size());
            analysis.setTotalCalls(callsToSave.size());
            analysis.setUnresolvedCalls(unresolvedCount);
            analysis.setFileStatsJson(objectMapper.writeValueAsString(fileStats));
            analysis = analysisRepository.save(analysis);

            activityRepository.save(ProjectAnalysisActivity.builder()
                    .user(user)
                    .projectId(project.getId())
                    .projectName(project.getName())
                    .actionType("ANALYSIS_COMPLETED")
                    .details("Analyzed " + fileStats.size() + " files, " + savedFunctions.size() + " functions, " + callsToSave.size() + " calls in " + durationMs + "ms")
                    .build());

            return toAnalysisDto(analysis);
        } catch (Exception e) {
            log.error("Project analysis failed for projectId={}: {}", projectId, e.getMessage(), e);
            project.setStatus(ProjectStatus.FAILED);
            projectRepository.save(project);

            analysis.setStatus(ProjectStatus.FAILED);
            analysis.setCompletedAt(LocalDateTime.now());
            analysis.setDurationMs(System.currentTimeMillis() - startMs);
            analysis.setErrorMessage(e.getMessage());
            analysisRepository.save(analysis);

            activityRepository.save(ProjectAnalysisActivity.builder()
                    .user(user)
                    .projectId(project.getId())
                    .projectName(project.getName())
                    .actionType("ANALYSIS_FAILED")
                    .details(e.getMessage())
                    .build());

            throw new IllegalStateException("Project analysis failed: " + e.getMessage(), e);
        }
    }

    private CodeFunction resolveCallee(
            ParsedCall pc,
            Map<String, CodeFunction> bySignature,
            Map<String, List<CodeFunction>> byClassAndName,
            Map<String, List<CodeFunction>> byName
    ) {
        if (pc.getTargetSignature() != null) {
            CodeFunction exact = bySignature.get(pc.getTargetSignature());
            if (exact != null) return exact;
        }
        if (pc.getTargetClassName() != null) {
            List<CodeFunction> clsMatches = byClassAndName.get(pc.getTargetClassName() + "." + pc.getCalleeName());
            if (clsMatches != null && !clsMatches.isEmpty()) {
                return clsMatches.get(0);
            }
        }
        List<CodeFunction> nameMatches = byName.get(pc.getCalleeName());
        if (nameMatches != null && nameMatches.size() == 1) {
            return nameMatches.get(0);
        }
        return null;
    }

    private List<Path> collectSourceFiles(Path rootDir) {
        try (Stream<Path> walk = Files.walk(rootDir)) {
            return walk.filter(Files::isRegularFile)
                    .filter(p -> !storageService.shouldIgnore(rootDir.relativize(p).toString().replace('\\', '/')))
                    .toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    @Transactional(readOnly = true)
    public ProjectAnalysisDto getLatestAnalysis(Long projectId, String username) {
        User user = projectManagementService.getUserByUsername(username);
        projectRepository.findByIdAndUserId(projectId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found or access denied"));
        ProjectAnalysis analysis = analysisRepository.findFirstByProjectIdOrderByStartedAtDesc(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("No analysis found for this project"));
        return toAnalysisDto(analysis);
    }

    @Transactional(readOnly = true)
    public ProjectGraphDto getProjectGraph(
            Long projectId,
            String username,
            String language,
            String filePath,
            String className,
            String packageName,
            String search
    ) {
        User user = projectManagementService.getUserByUsername(username);
        CodeProject project = projectRepository.findByIdAndUserId(projectId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found or access denied"));

        return buildProjectGraphDto(project, language, filePath, className, packageName, search);
    }

    @Transactional(readOnly = true)
    public ProjectGraphDto getProjectGraphForAdmin(Long projectId) {
        CodeProject project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        return buildProjectGraphDto(project, null, null, null, null, null);
    }

    private ProjectGraphDto buildProjectGraphDto(
            CodeProject project,
            String language,
            String filePath,
            String className,
            String packageName,
            String search
    ) {
        List<CodeFunction> allFunctions = functionRepository.findByProjectId(project.getId());
        String langFilter = blankToNull(language);
        String fileFilter = blankToNull(filePath);
        String classFilter = blankToNull(className);
        String pkgFilter = blankToNull(packageName);
        String searchFilter = blankToNull(search);

        List<CodeFunction> filteredFunctions = allFunctions.stream()
                .filter(f -> langFilter == null || (f.getLanguage() != null && f.getLanguage().equalsIgnoreCase(langFilter)))
                .filter(f -> fileFilter == null || fileFilter.equals(f.getFilePath()))
                .filter(f -> classFilter == null || classFilter.equals(f.getClassName()))
                .filter(f -> pkgFilter == null || pkgFilter.equals(f.getPackageName()))
                .filter(f -> searchFilter == null
                        || f.getName().toLowerCase().contains(searchFilter.toLowerCase())
                        || (f.getClassName() != null && f.getClassName().toLowerCase().contains(searchFilter.toLowerCase())))
                .sorted(Comparator.comparing(CodeFunction::getFilePath).thenComparingInt(CodeFunction::getLineNumber))
                .toList();

        Set<Long> visibleNodeIds = filteredFunctions.stream()
                .map(CodeFunction::getId)
                .collect(Collectors.toSet());

        List<FunctionCallEdgeDto> edges = callRepository.findByProjectIdWithFunctions(project.getId())
                .stream()
                .filter(fc -> fc.getCallee() != null)
                .filter(fc -> visibleNodeIds.contains(fc.getCaller().getId()) && visibleNodeIds.contains(fc.getCallee().getId()))
                .map(fc -> FunctionCallEdgeDto.builder()
                        .id(fc.getId())
                        .sourceId(fc.getCaller().getId())
                        .targetId(fc.getCallee().getId())
                        .sourceName(fc.getCaller().getName())
                        .targetName(fc.getCallee().getName())
                        .targetClassName(fc.getTargetClassName())
                        .lineNumber(fc.getLineNumber())
                        .isResolved(fc.getIsResolved())
                        .callType(fc.getCallType())
                        .build())
                .toList();

        return ProjectGraphDto.builder()
                .project(projectManagementService.toDto(project))
                .nodes(filteredFunctions.stream().map(this::toFunctionDto).toList())
                .edges(edges)
                .availableLanguages(allFunctions.stream().map(CodeFunction::getLanguage).filter(Objects::nonNull).distinct().sorted().toList())
                .availableClasses(allFunctions.stream().map(CodeFunction::getClassName).filter(Objects::nonNull).distinct().sorted().toList())
                .availableFiles(allFunctions.stream().map(CodeFunction::getFilePath).filter(Objects::nonNull).distinct().sorted().toList())
                .availablePackages(allFunctions.stream().map(CodeFunction::getPackageName).filter(s -> s != null && !s.isBlank()).distinct().sorted().toList())
                .build();
    }

    @Transactional(readOnly = true)
    public List<CodeFunctionDto> getFunctions(Long projectId, String username, String search) {
        User user = projectManagementService.getUserByUsername(username);
        projectRepository.findByIdAndUserId(projectId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found or access denied"));
        return functionRepository.findFilteredByProjectId(projectId, null, null, null, null, blankToNull(search))
                .stream()
                .map(this::toFunctionDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public CodeFunctionDto getFunctionDetails(Long projectId, Long functionId, String username) {
        User user = projectManagementService.getUserByUsername(username);
        projectRepository.findByIdAndUserId(projectId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found or access denied"));
        CodeFunction fn = functionRepository.findByIdAndProjectId(functionId, projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Function not found"));
        return toFunctionDto(fn);
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    public CodeFunctionDto toFunctionDto(CodeFunction f) {
        return CodeFunctionDto.builder()
                .id(f.getId())
                .name(f.getName())
                .signature(f.getSignature())
                .className(f.getClassName())
                .packageName(f.getPackageName())
                .filePath(f.getFilePath())
                .language(f.getLanguage())
                .lineNumber(f.getLineNumber())
                .endLineNumber(f.getEndLineNumber())
                .componentType(f.getComponentType())
                .incomingCount(f.getIncomingCount())
                .outgoingCount(f.getOutgoingCount())
                .sourceSnippet(f.getSourceSnippet())
                .cachedExplanation(f.getCachedExplanation())
                .explanationUpdatedAt(f.getExplanationUpdatedAt())
                .build();
    }

    public ProjectAnalysisDto toAnalysisDto(ProjectAnalysis a) {
        return ProjectAnalysisDto.builder()
                .id(a.getId())
                .projectId(a.getProject().getId())
                .status(a.getStatus())
                .startedAt(a.getStartedAt())
                .completedAt(a.getCompletedAt())
                .durationMs(a.getDurationMs())
                .totalFiles(a.getTotalFiles())
                .totalClasses(a.getTotalClasses())
                .totalFunctions(a.getTotalFunctions())
                .totalCalls(a.getTotalCalls())
                .unresolvedCalls(a.getUnresolvedCalls())
                .errorMessage(a.getErrorMessage())
                .fileStatsJson(a.getFileStatsJson())
                .build();
    }
}
