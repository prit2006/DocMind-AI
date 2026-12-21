package com.substring.docmind.repository.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.TopicPerformance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TopicPerformanceRepository extends JpaRepository<TopicPerformance, Long> {
    List<TopicPerformance> findByUserOrderByAccuracyPercentageAsc(User user);
    Optional<TopicPerformance> findByUserAndSubjectAndTopic(User user, String subject, String topic);
}
