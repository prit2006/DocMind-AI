package com.substring.docmind.controller.visualizer;

import com.substring.docmind.dto.ApiResponse;
import com.substring.docmind.dto.visualizer.ProjectGraphDto;
import com.substring.docmind.entity.User;
import com.substring.docmind.entity.visualizer.CodeProject;
import com.substring.docmind.entity.visualizer.ProjectAnalysis;
import com.substring.docmind.entity.visualizer.ProjectStatus;
import com.substring.docmind.exception.ResourceNotFoundException;
import com.substring.docmind.repository.UserRepository;
import com.substring.docmind.repository.visualizer.*;
import com.substring.docmind.service.visualizer.ProjectAnalysisService;
import com.substring.docmind.service.visualizer.ProjectManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/admin/project-analytics")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Project Analytics", description = "Admin-only analytics for Project Code Visualizer")
@RequiredArgsConstructor
public class AdminProjectAnalyticsController {

    private final UserRepository userRepository;
    private final CodeProjectRepository projectRepository;
    private final ProjectAnalysisRepository analysisRepository;
    private final ProjectAnalysisActivityRepository activityRepository;
    private final GeminiUsageLogRepository geminiUsageLogRepository;
    private final ProjectManagementService projectManagementService;
    private final ProjectAnalysisService projectAnalysisService;

    private <T> ResponseEntity<ApiResponse<T>> ok(String msg, T data) {
        return ResponseEntity.ok(ApiResponse.<T>builder()
                .success(true)
                .message(msg)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping("/overview")
    @Operation(summary = "Get global project visualizer analytics overview")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getOverview() {
        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("totalRegisteredUsers", userRepository.count());
        overview.put("usersWithProjects", projectRepository.countDistinctUsersWithProjects());
        overview.put("totalUploadedProjects", projectRepository.count());
        overview.put("totalAnalyzedProjects", projectRepository.countByStatus(ProjectStatus.ANALYZED));
        overview.put("totalFunctionsDetected", projectRepository.sumAllTotalFunctions());
        overview.put("totalFunctionRelationships", projectRepository.sumAllTotalCalls());
        overview.put("totalAnalysisFailures", analysisRepository.countByStatus(ProjectStatus.FAILED));
        overview.put("totalGeminiRequests", geminiUsageLogRepository.count());
        overview.put("totalGeminiTokens", geminiUsageLogRepository.sumAllTotalTokens());
        return ok("Admin project analytics overview fetched", overview);
    }

    @GetMapping("/users")
    @Operation(summary = "Get paginated, searchable user-wise project analytics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getUsersAnalytics(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search
    ) {
        List<User> allUsers = userRepository.findAll();
        String q = search != null ? search.trim().toLowerCase() : "";

        List<User> filtered = allUsers.stream()
                .filter(u -> q.isEmpty()
                        || (u.getUsername() != null && u.getUsername().toLowerCase().contains(q))
                        || (u.getEmail() != null && u.getEmail().toLowerCase().contains(q)))
                .toList();

        int fromIndex = Math.min(page * size, filtered.size());
        int toIndex = Math.min(fromIndex + size, filtered.size());
        List<User> pagedUsers = filtered.subList(fromIndex, toIndex);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (User u : pagedUsers) {
            List<CodeProject> userProjects = projectRepository.findByUserIdOrderByUpdatedAtDesc(u.getId());
            long analyzedCount = userProjects.stream().filter(p -> p.getStatus() == ProjectStatus.ANALYZED).count();
            long totalFunctions = userProjects.stream().mapToLong(p -> p.getTotalFunctions() != null ? p.getTotalFunctions() : 0).sum();
            long totalCalls = userProjects.stream().mapToLong(p -> p.getTotalCalls() != null ? p.getTotalCalls() : 0).sum();
            LocalDateTime lastUpload = userProjects.stream()
                    .map(CodeProject::getCreatedAt)
                    .filter(Objects::nonNull)
                    .max(LocalDateTime::compareTo)
                    .orElse(null);
            LocalDateTime lastAnalysis = userProjects.stream()
                    .map(CodeProject::getLastAnalyzedAt)
                    .filter(Objects::nonNull)
                    .max(LocalDateTime::compareTo)
                    .orElse(null);

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("userId", u.getId());
            row.put("username", u.getUsername());
            row.put("email", u.getEmail());
            row.put("role", u.getRole());
            row.put("totalUploadedProjects", userProjects.size());
            row.put("totalAnalyzedProjects", analyzedCount);
            row.put("totalDetectedFunctions", totalFunctions);
            row.put("totalFunctionRelationships", totalCalls);
            row.put("lastProjectUpload", lastUpload);
            row.put("lastAnalysisDate", lastAnalysis);
            rows.add(row);
        }

        return ok("User-wise project analytics fetched", Map.of(
                "content", rows,
                "totalElements", filtered.size(),
                "page", page,
                "size", size
        ));
    }

    @GetMapping("/users/{userId}")
    @Operation(summary = "Get detailed project analytics for a specific user")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getUserDetail(@PathVariable Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        List<CodeProject> projects = projectRepository.findByUserIdOrderByUpdatedAtDesc(userId);
        List<ProjectAnalysis> analyses = new ArrayList<>();
        for (CodeProject p : projects) {
            analyses.addAll(analysisRepository.findByProjectIdOrderByStartedAtDesc(p.getId()));
        }

        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("userId", user.getId());
        detail.put("username", user.getUsername());
        detail.put("email", user.getEmail());
        detail.put("projects", projects.stream().map(projectManagementService::toDto).toList());
        detail.put("analysisHistory", analyses.stream().map(projectAnalysisService::toAnalysisDto).toList());
        detail.put("analysisFailures", analyses.stream()
                .filter(a -> a.getStatus() == ProjectStatus.FAILED)
                .map(projectAnalysisService::toAnalysisDto)
                .toList());
        detail.put("geminiRequests", geminiUsageLogRepository.countByUserId(userId));
        detail.put("geminiTokens", geminiUsageLogRepository.sumTotalTokensByUserId(userId));
        return ok("User project detail fetched", detail);
    }

    @GetMapping("/projects")
    @Operation(summary = "Get paginated list of all uploaded projects")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAllProjects(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Page<CodeProject> paged = projectRepository.findAllByOrderByUpdatedAtDesc(PageRequest.of(page, size));
        return ok("All projects fetched", Map.of(
                "content", paged.getContent().stream().map(projectManagementService::toDto).toList(),
                "totalElements", paged.getTotalElements(),
                "page", page,
                "size", size
        ));
    }

    @GetMapping("/projects/{projectId}/graph")
    @Operation(summary = "Inspect any user's project call graph in read-only mode")
    public ResponseEntity<ApiResponse<ProjectGraphDto>> getProjectGraphReadOnly(@PathVariable Long projectId) {
        return ok("Project graph fetched for admin", projectAnalysisService.getProjectGraphForAdmin(projectId));
    }

    @GetMapping("/activity")
    @Operation(summary = "Get paginated project analysis activity feed")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getActivity(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        var paged = activityRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size));
        return ok("Project activity fetched", Map.of(
                "content", paged.getContent(),
                "totalElements", paged.getTotalElements(),
                "page", page,
                "size", size
        ));
    }
}
