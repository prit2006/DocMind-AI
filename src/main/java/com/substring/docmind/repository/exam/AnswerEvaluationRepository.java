package com.substring.docmind.repository.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.AnswerEvaluation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AnswerEvaluationRepository extends JpaRepository<AnswerEvaluation, Long> {
    Page<AnswerEvaluation> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);
    List<AnswerEvaluation> findByUserOrderByCreatedAtDesc(User user);
    Optional<AnswerEvaluation> findByIdAndUser(Long id, User user);
    long countByUser(User user);
}
