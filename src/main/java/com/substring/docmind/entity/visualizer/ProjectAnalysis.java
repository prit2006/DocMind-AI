package com.substring.docmind.entity.visualizer;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "project_analyses", indexes = {
        @Index(name = "idx_project_analysis_project_id", columnList = "project_id"),
        @Index(name = "idx_project_analysis_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProjectAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    @JsonIgnore
    private CodeProject project;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ProjectStatus status;

    @Column(nullable = false)
    private LocalDateTime startedAt;

    private LocalDateTime completedAt;

    private Long durationMs;

    @Builder.Default
    private Integer totalFiles = 0;

    @Builder.Default
    private Integer totalClasses = 0;

    @Builder.Default
    private Integer totalFunctions = 0;

    @Builder.Default
    private Integer totalCalls = 0;

    @Builder.Default
    private Integer unresolvedCalls = 0;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    @Column(columnDefinition = "TEXT")
    private String fileStatsJson;
}
