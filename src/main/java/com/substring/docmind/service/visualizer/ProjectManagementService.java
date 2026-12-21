package com.substring.docmind.service.visualizer;

import com.substring.docmind.dto.visualizer.CodeProjectDto;
import com.substring.docmind.dto.visualizer.ProjectDashboardDto;
import com.substring.docmind.entity.User;
import com.substring.docmind.entity.visualizer.CodeProject;
import com.substring.docmind.entity.visualizer.ProjectAnalysisActivity;
import com.substring.docmind.entity.visualizer.ProjectStatus;
import com.substring.docmind.exception.ResourceNotFoundException;
import com.substring.docmind.repository.UserRepository;
import com.substring.docmind.repository.visualizer.CodeProjectRepository;
import com.substring.docmind.repository.visualizer.ProjectAnalysisActivityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProjectManagementService {

    private final CodeProjectRepository projectRepository;
    private final ProjectAnalysisActivityRepository activityRepository;
    private final UserRepository userRepository;
    private final ProjectStorageService storageService;

    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    @Transactional
    public CodeProjectDto uploadProject(MultipartFile file, String projectName, String description, Long existingProjectId, String username) {
        User user = getUserByUsername(username);
        if (projectName == null || projectName.isBlank()) {
            throw new IllegalArgumentException("Project name is required");
        }

        Path extractedDir = storageService.storeAndExtractZip(file, user.getId());

        CodeProject project;
        if (existingProjectId != null) {
            project = projectRepository.findByIdAndUserId(existingProjectId, user.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Project not found or access denied"));
            if (project.getStoragePath() != null) {
                storageService.deleteDirectoryQuietly(Paths.get(project.getStoragePath()));
            }
            project.setName(projectName.trim());
            project.setDescription(description);
            project.setOriginalFileName(file.getOriginalFilename());
            project.setFileSizeBytes(file.getSize());
            project.setStoragePath(extractedDir.toString());
            project.setStatus(ProjectStatus.UPLOADED);
        } else {
            project = CodeProject.builder()
                    .user(user)
                    .name(projectName.trim())
                    .description(description)
                    .originalFileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : "project.zip")
                    .fileSizeBytes(file.getSize())
                    .storagePath(extractedDir.toString())
                    .status(ProjectStatus.UPLOADED)
                    .build();
        }

        CodeProject saved = projectRepository.save(project);

        activityRepository.save(ProjectAnalysisActivity.builder()
                .user(user)
                .projectId(saved.getId())
                .projectName(saved.getName())
                .actionType(existingProjectId != null ? "PROJECT_REUPLOADED" : "PROJECT_UPLOADED")
                .details("Uploaded " + saved.getOriginalFileName() + " (" + saved.getFileSizeBytes() + " bytes)")
                .build());

        return toDto(saved);
    }

    @Transactional
    public CodeProjectDto importFromGitHub(String githubUrl, String projectName, String description, String username) {
        User user = getUserByUsername(username);
        var result = storageService.storeAndExtractFromGitHub(githubUrl, user.getId());
        String finalName = (projectName != null && !projectName.isBlank()) ? projectName.trim() : result.repoName();

        CodeProject project = CodeProject.builder()
                .user(user)
                .name(finalName)
                .description(description != null && !description.isBlank() ? description : "Imported from " + githubUrl)
                .originalFileName(result.repoName() + ".zip")
                .fileSizeBytes(result.sizeBytes())
                .storagePath(result.extractedDir().toString())
                .status(ProjectStatus.UPLOADED)
                .build();

        CodeProject saved = projectRepository.save(project);

        activityRepository.save(ProjectAnalysisActivity.builder()
                .user(user)
                .projectId(saved.getId())
                .projectName(saved.getName())
                .actionType("PROJECT_IMPORTED_GITHUB")
                .details("Imported from " + githubUrl)
                .build());

        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public ProjectDashboardDto getUserDashboard(String username) {
        User user = getUserByUsername(username);
        List<CodeProjectDto> projects = projectRepository.findByUserIdOrderByUpdatedAtDesc(user.getId())
                .stream()
                .map(this::toDto)
                .toList();

        return ProjectDashboardDto.builder()
                .totalProjects(projectRepository.countByUserId(user.getId()))
                .analyzedProjects(projectRepository.countByUserIdAndStatus(user.getId(), ProjectStatus.ANALYZED))
                .totalFunctions(projectRepository.sumTotalFunctionsByUserId(user.getId()))
                .totalRelationships(projectRepository.sumTotalCallsByUserId(user.getId()))
                .projects(projects)
                .build();
    }

    @Transactional(readOnly = true)
    public CodeProjectDto getProject(Long projectId, String username) {
        User user = getUserByUsername(username);
        CodeProject project = projectRepository.findByIdAndUserId(projectId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found or access denied"));
        return toDto(project);
    }

    @Transactional
    public void deleteProject(Long projectId, String username) {
        User user = getUserByUsername(username);
        CodeProject project = projectRepository.findByIdAndUserId(projectId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found or access denied"));

        if (project.getStoragePath() != null) {
            storageService.deleteDirectoryQuietly(Paths.get(project.getStoragePath()));
        }

        activityRepository.save(ProjectAnalysisActivity.builder()
                .user(user)
                .projectId(project.getId())
                .projectName(project.getName())
                .actionType("PROJECT_DELETED")
                .details("Deleted project " + project.getName())
                .build());

        projectRepository.delete(project);
    }

    public CodeProjectDto toDto(CodeProject p) {
        return CodeProjectDto.builder()
                .id(p.getId())
                .name(p.getName())
                .description(p.getDescription())
                .originalFileName(p.getOriginalFileName())
                .fileSizeBytes(p.getFileSizeBytes())
                .languages(p.getLanguages())
                .status(p.getStatus())
                .totalFiles(p.getTotalFiles())
                .totalClasses(p.getTotalClasses())
                .totalFunctions(p.getTotalFunctions())
                .totalCalls(p.getTotalCalls())
                .unresolvedCalls(p.getUnresolvedCalls())
                .architectureSummary(p.getArchitectureSummary())
                .lastAnalyzedAt(p.getLastAnalyzedAt())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }
}
