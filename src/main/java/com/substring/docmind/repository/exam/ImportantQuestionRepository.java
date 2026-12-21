package com.substring.docmind.repository.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.ImportantQuestion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ImportantQuestionRepository extends JpaRepository<ImportantQuestion, Long> {
    Page<ImportantQuestion> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);
    List<ImportantQuestion> findByUserAndSavedTrueOrderByCreatedAtDesc(User user);
    Optional<ImportantQuestion> findByIdAndUser(Long id, User user);
    long countByUser(User user);
}
