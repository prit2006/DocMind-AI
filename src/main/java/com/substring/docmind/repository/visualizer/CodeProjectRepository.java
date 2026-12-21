package com.substring.docmind.repository.visualizer;

import com.substring.docmind.entity.visualizer.CodeProject;
import com.substring.docmind.entity.visualizer.ProjectStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CodeProjectRepository extends JpaRepository<CodeProject, Long> {

    List<CodeProject> findByUserIdOrderByUpdatedAtDesc(Long userId);

    Optional<CodeProject> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);

    long countByUserIdAndStatus(Long userId, ProjectStatus status);

    long countByStatus(ProjectStatus status);

    @Query("SELECT COALESCE(SUM(p.totalFunctions), 0) FROM CodeProject p WHERE p.user.id = :userId")
    long sumTotalFunctionsByUserId(@Param("userId") Long userId);

    @Query("SELECT COALESCE(SUM(p.totalCalls), 0) FROM CodeProject p WHERE p.user.id = :userId")
    long sumTotalCallsByUserId(@Param("userId") Long userId);

    @Query("SELECT COALESCE(SUM(p.totalFunctions), 0) FROM CodeProject p")
    long sumAllTotalFunctions();

    @Query("SELECT COALESCE(SUM(p.totalCalls), 0) FROM CodeProject p")
    long sumAllTotalCalls();

    @Query("SELECT COUNT(DISTINCT p.user.id) FROM CodeProject p")
    long countDistinctUsersWithProjects();

    Page<CodeProject> findAllByOrderByUpdatedAtDesc(Pageable pageable);

    List<CodeProject> findByUserId(Long userId);
}
