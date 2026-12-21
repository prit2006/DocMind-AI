package com.substring.docmind.repository.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.ExamPreparationSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExamPreparationSessionRepository extends JpaRepository<ExamPreparationSession, Long> {
    Page<ExamPreparationSession> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);
    List<ExamPreparationSession> findByUserOrderByCreatedAtDesc(User user);
    Optional<ExamPreparationSession> findByIdAndUser(Long id, User user);
    long countByUser(User user);
}
