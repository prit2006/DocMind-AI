package com.substring.docmind.entity.exam;

import com.substring.docmind.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "exam_preparation_sessions", indexes = {
        @Index(name = "idx_exam_session_user", columnList = "user_id"),
        @Index(name = "idx_exam_session_created", columnList = "created_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamPreparationSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private String documentId;
    private String documentName;

    @Column(nullable = false)
    private String subject;

    private String chapter;

    @Column(nullable = false)
    private String difficulty;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String generatedContent;

    @Column(columnDefinition = "TEXT")
    private String sourceReferences;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
