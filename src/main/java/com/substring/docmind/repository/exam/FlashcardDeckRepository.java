package com.substring.docmind.repository.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.FlashcardDeck;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FlashcardDeckRepository extends JpaRepository<FlashcardDeck, Long> {
    Page<FlashcardDeck> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);
    Optional<FlashcardDeck> findByIdAndUser(Long id, User user);
    long countByUser(User user);
}
