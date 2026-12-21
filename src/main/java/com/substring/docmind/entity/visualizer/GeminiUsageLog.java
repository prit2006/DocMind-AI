package com.substring.docmind.entity.visualizer;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.substring.docmind.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "gemini_usage_logs", indexes = {
        @Index(name = "idx_gemini_usage_user_id", columnList = "user_id"),
        @Index(name = "idx_gemini_usage_project_id", columnList = "project_id"),
        @Index(name = "idx_gemini_usage_created_at", columnList = "createdAt")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GeminiUsageLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    @Column(name = "project_id")
    private Long projectId;

    @Column(name = "function_id")
    private Long functionId;

    @Column(nullable = false, length = 50)
    private String requestType;

    @Builder.Default
    private Integer promptTokens = 0;

    @Builder.Default
    private Integer completionTokens = 0;

    @Builder.Default
    private Integer totalTokens = 0;

    @Builder.Default
    private Boolean cached = false;

    @Builder.Default
    private Boolean success = true;

    @Column(length = 500)
    private String errorMessage;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
