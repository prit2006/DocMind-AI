package com.substring.docmind.repository.exam;

import com.substring.docmind.entity.exam.Flashcard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FlashcardRepository extends JpaRepository<Flashcard, Long> {
    Optional<Flashcard> findByIdAndDeckUserId(Long id, Long userId);
}
