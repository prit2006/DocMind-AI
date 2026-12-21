package com.substring.docmind.controller.visualizer;

import com.substring.docmind.dto.ApiResponse;
import com.substring.docmind.dto.visualizer.CodeProjectDto;
import com.substring.docmind.dto.visualizer.ProjectDashboardDto;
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

@RestController
@RequestMapping("/api/v1/projects")
@Tag(name = "Project Code Visualizer", description = "Endpoints for uploading, analyzing, and visualizing software projects")
@RequiredArgsConstructor
public class ProjectVisualizerController {

    private final ProjectManagementService projectManagementService;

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
                file, projectName, description, projectId, authentication.getName()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<CodeProjectDto>builder()
                .success(true)
                .message("Project uploaded successfully")
                .data(dto)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping
    @Operation(summary = "Get current user's projects and dashboard stats")
    public ResponseEntity<ApiResponse<ProjectDashboardDto>> getProjects(Authentication authentication) {
        return ok("Projects fetched successfully", projectManagementService.getUserDashboard(authentication.getName()));
    }

    @GetMapping("/{projectId}")
    @Operation(summary = "Get a specific project by ID")
    public ResponseEntity<ApiResponse<CodeProjectDto>> getProject(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        return ok("Project fetched successfully", projectManagementService.getProject(projectId, authentication.getName()));
    }

    @DeleteMapping("/{projectId}")
    @Operation(summary = "Delete a project")
    public ResponseEntity<ApiResponse<Void>> deleteProject(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        projectManagementService.deleteProject(projectId, authentication.getName());
        return ok("Project deleted successfully", null);
    }
}
