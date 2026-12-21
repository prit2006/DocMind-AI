package com.substring.docmind.repository.visualizer;

import com.substring.docmind.entity.visualizer.ProjectAnalysis;
import com.substring.docmind.entity.visualizer.ProjectStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectAnalysisRepository extends JpaRepository<ProjectAnalysis, Long> {

    List<ProjectAnalysis> findByProjectIdOrderByStartedAtDesc(Long projectId);

    Optional<ProjectAnalysis> findFirstByProjectIdOrderByStartedAtDesc(Long projectId);

    long countByStatus(ProjectStatus status);

    void deleteByProjectId(Long projectId);
}
