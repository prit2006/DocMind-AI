package com.substring.docmind.entity.visualizer;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.substring.docmind.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "project_analysis_activities", indexes = {
        @Index(name = "idx_proj_activity_user_id", columnList = "user_id"),
        @Index(name = "idx_proj_activity_project_id", columnList = "project_id"),
        @Index(name = "idx_proj_activity_created_at", columnList = "createdAt")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProjectAnalysisActivity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    @Column(name = "project_id")
    private Long projectId;

    @Column(length = 200)
    private String projectName;

    @Column(nullable = false, length = 60)
    private String actionType;

    @Column(length = 1000)
    private String details;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
