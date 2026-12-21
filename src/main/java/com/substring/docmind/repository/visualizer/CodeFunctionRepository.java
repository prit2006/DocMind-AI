package com.substring.docmind.repository.visualizer;

import com.substring.docmind.entity.visualizer.CodeFunction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CodeFunctionRepository extends JpaRepository<CodeFunction, Long> {

    List<CodeFunction> findByProjectId(Long projectId);

    Optional<CodeFunction> findByIdAndProjectId(Long id, Long projectId);

    @Query("""
            SELECT f FROM CodeFunction f
            WHERE f.project.id = :projectId
              AND (:language IS NULL OR LOWER(f.language) = LOWER(:language))
              AND (:filePath IS NULL OR f.filePath = :filePath)
              AND (:className IS NULL OR f.className = :className)
              AND (:packageName IS NULL OR f.packageName = :packageName)
              AND (:search IS NULL OR LOWER(f.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(f.className, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY f.filePath ASC, f.lineNumber ASC
            """)
    List<CodeFunction> findFilteredByProjectId(
            @Param("projectId") Long projectId,
            @Param("language") String language,
            @Param("filePath") String filePath,
            @Param("className") String className,
            @Param("packageName") String packageName,
            @Param("search") String search
    );

    @Modifying
    @Query("DELETE FROM CodeFunction f WHERE f.project.id = :projectId")
    void deleteByProjectId(@Param("projectId") Long projectId);
}
