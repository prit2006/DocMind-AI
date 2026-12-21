package com.substring.docmind.entity.exam;

import com.substring.docmind.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "revision_notes", indexes = {
        @Index(name = "idx_rev_note_user", columnList = "user_id"),
        @Index(name = "idx_rev_note_type", columnList = "note_type")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RevisionNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private String documentId;

    @Column(nullable = false)
    private String subject;

    private String chapter;
    private String topic;

    @Column(name = "note_type", nullable = false)
    private String noteType; // QUICK_REVISION or LAST_MINUTE

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    @Column(columnDefinition = "TEXT")
    private String keyTakeaways;

    @Column(columnDefinition = "TEXT")
    private String formulas;

    @Column(columnDefinition = "TEXT")
    private String checklist;

    @Column(nullable = false)
    @Builder.Default
    private boolean saved = true;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
