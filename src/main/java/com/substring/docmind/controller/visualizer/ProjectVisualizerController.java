package com.substring.docmind.controller.visualizer;

import com.substring.docmind.dto.ApiResponse;
import com.substring.docmind.dto.visualizer.*;
import com.substring.docmind.entity.User;
import com.substring.docmind.service.visualizer.ProjectAnalysisService;
import com.substring.docmind.service.visualizer.ProjectGeminiService;
import com.substring.docmind.service.visualizer.ProjectManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/projects")
@Tag(name = "Project Code Visualizer", description = "Endpoints for uploading, analyzing, and visualizing software projects")
@RequiredArgsConstructor
public class ProjectVisualizerController {

    private final ProjectManagementService projectManagementService;
    private final ProjectAnalysisService projectAnalysisService;
    private final ProjectGeminiService projectGeminiService;

    private String getUsername(Authentication authentication) {
        if (authentication.getPrincipal() instanceof User u) {
            return u.getUsername();
        }
        return getUsername(authentication);
    }

    private <T> ResponseEntity<ApiResponse<T>> ok(String message, T data) {
        return ResponseEntity.ok(ApiResponse.<T>builder()
                .success(true)
                .message(message)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a project ZIP archive")
    public ResponseEntity<ApiResponse<CodeProjectDto>> uploadProject(
            @RequestParam("file") MultipartFile file,
            @RequestParam("projectName") String projectName,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "projectId", required = false) Long projectId,
            Authentication authentication
    ) {
        CodeProjectDto dto = projectManagementService.uploadProject(
                file, projectName, description, projectId, getUsername(authentication)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<CodeProjectDto>builder()
                .success(true)
                .message("Project uploaded successfully")
                .data(dto)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @PostMapping("/import-github")
    @Operation(summary = "Import a public GitHub repository by URL")
    public ResponseEntity<ApiResponse<CodeProjectDto>> importFromGitHub(
            @RequestBody java.util.Map<String, String> body,
            Authentication authentication
    ) {
        CodeProjectDto dto = projectManagementService.importFromGitHub(
                body.get("githubUrl"),
                body.get("projectName"),
                body.get("description"),
                getUsername(authentication)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<CodeProjectDto>builder()
                .success(true)
                .message("GitHub repository imported successfully")
                .data(dto)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping
    @Operation(summary = "Get current user's projects and dashboard stats")
    public ResponseEntity<ApiResponse<ProjectDashboardDto>> getProjects(Authentication authentication) {
        return ok("Projects fetched successfully", projectManagementService.getUserDashboard(getUsername(authentication)));
    }

    @GetMapping("/{projectId}")
    @Operation(summary = "Get a specific project by ID")
    public ResponseEntity<ApiResponse<CodeProjectDto>> getProject(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        return ok("Project fetched successfully", projectManagementService.getProject(projectId, getUsername(authentication)));
    }

    @DeleteMapping("/{projectId}")
    @Operation(summary = "Delete a project")
    public ResponseEntity<ApiResponse<Void>> deleteProject(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        projectManagementService.deleteProject(projectId, getUsername(authentication));
        return ok("Project deleted successfully", null);
    }

    @PostMapping("/{projectId}/analyze")
    @Operation(summary = "Run static code analysis on an uploaded project")
    public ResponseEntity<ApiResponse<ProjectAnalysisDto>> analyzeProject(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        return ok("Project analyzed successfully",
                projectAnalysisService.analyzeProject(projectId, getUsername(authentication)));
    }

    @GetMapping("/{projectId}/analysis")
    @Operation(summary = "Get latest analysis status and metrics for a project")
    public ResponseEntity<ApiResponse<ProjectAnalysisDto>> getLatestAnalysis(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        return ok("Analysis fetched successfully",
                projectAnalysisService.getLatestAnalysis(projectId, getUsername(authentication)));
    }

    @GetMapping("/{projectId}/graph")
    @Operation(summary = "Get function call graph for a project")
    public ResponseEntity<ApiResponse<ProjectGraphDto>> getProjectGraph(
            @PathVariable Long projectId,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String filePath,
            @RequestParam(required = false) String className,
            @RequestParam(required = false) String packageName,
            @RequestParam(required = false) String search,
            Authentication authentication
    ) {
        return ok("Project graph fetched successfully",
                projectAnalysisService.getProjectGraph(
                        projectId, getUsername(authentication), language, filePath, className, packageName, search));
    }

    @GetMapping("/{projectId}/functions")
    @Operation(summary = "List functions detected in a project")
    public ResponseEntity<ApiResponse<List<CodeFunctionDto>>> getFunctions(
            @PathVariable Long projectId,
            @RequestParam(required = false) String search,
            Authentication authentication
    ) {
        return ok("Functions fetched successfully",
                projectAnalysisService.getFunctions(projectId, getUsername(authentication), search));
    }

    @GetMapping("/{projectId}/functions/{functionId}")
    @Operation(summary = "Get details of a specific function")
    public ResponseEntity<ApiResponse<CodeFunctionDto>> getFunctionDetails(
            @PathVariable Long projectId,
            @PathVariable Long functionId,
            Authentication authentication
    ) {
        return ok("Function details fetched successfully",
                projectAnalysisService.getFunctionDetails(projectId, functionId, getUsername(authentication)));
    }

    @PostMapping("/{projectId}/functions/{functionId}/explain")
    @Operation(summary = "Explain a function, class, calling flow, or project architecture using Gemini")
    public ResponseEntity<ApiResponse<ExplainFunctionResponse>> explainFunction(
            @PathVariable Long projectId,
            @PathVariable Long functionId,
            @RequestBody(required = false) ExplainFunctionRequest request,
            Authentication authentication
    ) {
        return ok("Explanation generated successfully",
                projectGeminiService.explain(projectId, functionId, request, getUsername(authentication)));
    }
}
