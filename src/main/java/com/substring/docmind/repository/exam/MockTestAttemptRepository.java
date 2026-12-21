package com.substring.docmind.repository.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.MockTestAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MockTestAttemptRepository extends JpaRepository<MockTestAttempt, Long> {
    List<MockTestAttempt> findByUserOrderByStartedAtDesc(User user);
    Optional<MockTestAttempt> findByIdAndUser(Long id, User user);
    long countByUser(User user);
    void deleteByMockTestId(Long mockTestId);

    @Query("SELECT COALESCE(AVG(CASE WHEN m.totalMarks > 0 THEN (m.obtainedMarks * 100.0 / m.totalMarks) ELSE 0.0 END), 0.0) FROM MockTestAttempt m WHERE m.user = :user AND m.status <> 'IN_PROGRESS'")
    Double findAveragePercentageByUser(@Param("user") User user);
}
