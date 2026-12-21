package com.substring.docmind.entity.exam;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "flashcards", indexes = {
        @Index(name = "idx_flashcard_deck", columnList = "deck_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Flashcard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "deck_id", nullable = false)
    private FlashcardDeck deck;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String frontText;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String backText;

    @Column(nullable = false)
    @Builder.Default
    private boolean known = false;

    @Column(nullable = false)
    @Builder.Default
    private Integer reviewCount = 0;

    private LocalDateTime lastReviewedAt;
}
