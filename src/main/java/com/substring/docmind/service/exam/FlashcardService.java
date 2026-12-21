package com.substring.docmind.service.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.Flashcard;
import com.substring.docmind.entity.exam.FlashcardDeck;
import com.substring.docmind.exception.ResourceNotFoundException;
import com.substring.docmind.repository.exam.FlashcardDeckRepository;
import com.substring.docmind.repository.exam.FlashcardRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FlashcardService {

    private final FlashcardDeckRepository deckRepository;
    private final FlashcardRepository flashcardRepository;
    private final ExamAiService examAiService;
    private final UserActivityService userActivityService;

    @Data
    public static class GeneratedFlashcardDeck {
        private String title;
        private List<GeneratedCard> cards;
    }

    @Data
    public static class GeneratedCard {
        private String frontText;
        private String backText;
    }

    @Transactional
    public FlashcardDeck generateDeck(User user, String documentId, String subject, String topic, int count) {
        int safeCount = Math.min(Math.max(count, 3), 25);
        String query = subject + (topic != null ? " " + topic : "");
        ExamAiService.RagContext rag = examAiService.retrieveUserContext(query, documentId, user, 6);

        String prompt = String.format("""
                Generate %d study flashcards from the document context below.
                Subject: %s
                Topic: %s

                Document Context:
                %s

                Requirements:
                - Front side: concise question or concept.
                - Back side: clear, accurate answer or explanation.
                - Return JSON with schema:
                  {
                    "title": "...",
                    "cards": [
                      { "frontText": "...", "backText": "..." }
                    ]
                  }
                """, safeCount, subject, topic != null ? topic : "General", rag.contextText());

        GeneratedFlashcardDeck generated = examAiService.generateJson(prompt, GeneratedFlashcardDeck.class);
        LocalDateTime now = LocalDateTime.now();

        FlashcardDeck deck = FlashcardDeck.builder()
                .user(user)
                .documentId(documentId)
                .title(generated.getTitle() != null ? generated.getTitle() : subject + " Flashcards")
                .subject(subject)
                .topic(topic)
                .createdAt(now)
                .updatedAt(now)
                .build();

        if (generated.getCards() != null) {
            for (GeneratedCard c : generated.getCards()) {
                if (c.getFrontText() == null || c.getBackText() == null) continue;
                deck.getCards().add(Flashcard.builder()
                        .deck(deck)
                        .frontText(c.getFrontText())
                        .backText(c.getBackText())
                        .known(false)
                        .reviewCount(0)
                        .build());
            }
        }

        FlashcardDeck saved = deckRepository.save(deck);
        userActivityService.logActivity(
                user,
                "FLASHCARDS_GENERATED",
                "Generated Flashcard Deck: " + saved.getTitle(),
                subject,
                documentId,
                saved.getId(),
                "COMPLETED",
                null,
                null,
                null
        );
        return saved;
    }

    @Transactional
    public Flashcard updateCardProgress(User user, Long cardId, boolean known) {
        Flashcard card = flashcardRepository.findByIdAndDeckUserId(cardId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Flashcard not found"));
        card.setKnown(known);
        card.setReviewCount(card.getReviewCount() + 1);
        card.setLastReviewedAt(LocalDateTime.now());
        Flashcard saved = flashcardRepository.save(card);

        userActivityService.logActivity(
                user,
                "FLASHCARDS_REVISED",
                "Revised Flashcard in " + card.getDeck().getTitle(),
                card.getDeck().getSubject(),
                card.getDeck().getDocumentId(),
                card.getDeck().getId(),
                known ? "KNOWN" : "NEEDS_REVIEW",
                null,
                null,
                null
        );
        return saved;
    }

    public Page<FlashcardDeck> getUserDecks(User user, Pageable pageable) {
        return deckRepository.findByUserOrderByCreatedAtDesc(user, pageable);
    }

    public FlashcardDeck getDeck(Long id, User user) {
        return deckRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Flashcard deck not found"));
    }
}
