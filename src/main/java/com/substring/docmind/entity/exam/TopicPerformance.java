package com.substring.docmind.entity.exam;

import com.substring.docmind.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "topic_performances", indexes = {
        @Index(name = "idx_topic_perf_user", columnList = "user_id"),
        @Index(name = "idx_topic_perf_subject", columnList = "subject")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TopicPerformance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String subject;

    @Column(nullable = false)
    private String topic;

    @Column(nullable = false)
    @Builder.Default
    private Integer totalAttempts = 0;

    @Column(nullable = false)
    @Builder.Default
    private Integer correctAttempts = 0;

    @Column(nullable = false)
    @Builder.Default
    private Double accuracyPercentage = 0.0;

    @Column(name = "last_updated", nullable = false)
    private LocalDateTime lastUpdated;
}
