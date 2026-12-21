package com.substring.docmind.repository.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {
    List<QuizAttempt> findByUserOrderByAttemptedAtDesc(User user);
    Optional<QuizAttempt> findByIdAndUser(Long id, User user);
    long countByUser(User user);
    void deleteByQuizId(Long quizId);

    @Query("SELECT COALESCE(AVG(q.score), 0.0) FROM QuizAttempt q WHERE q.user = :user")
    Double findAverageScoreByUser(@Param("user") User user);
}
