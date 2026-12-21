package com.substring.docmind.entity.exam;

import com.substring.docmind.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "important_questions", indexes = {
        @Index(name = "idx_imp_q_user", columnList = "user_id"),
        @Index(name = "idx_imp_q_subject", columnList = "subject")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ImportantQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id")
    private ExamPreparationSession session;

    private String documentId;

    @Column(nullable = false)
    private String subject;

    private String chapter;

    @Column(nullable = false)
    private Integer marks;

    @Column(nullable = false)
    private String questionType;

    @Column(nullable = false)
    private String difficulty;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String questionText;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String answerText;

    private String sourceReference;

    @Column(nullable = false)
    @Builder.Default
    private boolean saved = true;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
