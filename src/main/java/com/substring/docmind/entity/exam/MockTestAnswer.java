package com.substring.docmind.entity.exam;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "mock_test_answers", indexes = {
        @Index(name = "idx_mock_ans_attempt", columnList = "attempt_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MockTestAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attempt_id", nullable = false)
    private MockTestAttempt attempt;

    @Column(nullable = false)
    private Integer questionIndex;

    @Column(nullable = false)
    private String questionType; // MCQ, DESCRIPTIVE

    private Integer selectedOptionIndex;

    @Column(columnDefinition = "TEXT")
    private String descriptiveAnswer;

    @Column(nullable = false)
    @Builder.Default
    private boolean markedForReview = false;

    @Column(nullable = false)
    private Double marksAwarded;

    @Column(nullable = false)
    private Integer maxMarks;

    @Column(columnDefinition = "TEXT")
    private String feedback;
}
