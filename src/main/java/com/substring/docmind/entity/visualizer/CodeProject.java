package com.substring.docmind.entity.visualizer;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.substring.docmind.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "code_projects", indexes = {
        @Index(name = "idx_code_project_user_id", columnList = "user_id"),
        @Index(name = "idx_code_project_status", columnList = "status"),
        @Index(name = "idx_code_project_created_at", columnList = "createdAt")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CodeProject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false, length = 255)
    private String originalFileName;

    @Column(nullable = false)
    private Long fileSizeBytes;

    @Column(nullable = false, length = 500)
    private String storagePath;

    @Column(length = 255)
    private String languages;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private ProjectStatus status = ProjectStatus.UPLOADED;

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
    private String architectureSummary;

    private LocalDateTime lastAnalyzedAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @JsonIgnore
    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ProjectAnalysis> analyses = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<CodeFunction> functions = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<FunctionCall> functionCalls = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
