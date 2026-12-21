package com.substring.docmind.repository.visualizer;

import com.substring.docmind.entity.visualizer.ProjectAnalysisActivity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectAnalysisActivityRepository extends JpaRepository<ProjectAnalysisActivity, Long> {

    Page<ProjectAnalysisActivity> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<ProjectAnalysisActivity> findByUserIdOrderByCreatedAtDesc(Long userId);
}
