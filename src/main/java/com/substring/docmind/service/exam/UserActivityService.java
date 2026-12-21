package com.substring.docmind.service.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.TopicPerformance;
import com.substring.docmind.entity.exam.UserActivity;
import com.substring.docmind.repository.exam.TopicPerformanceRepository;
import com.substring.docmind.repository.exam.UserActivityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class UserActivityService {

    private final UserActivityRepository userActivityRepository;
    private final TopicPerformanceRepository topicPerformanceRepository;

    @Transactional
    public UserActivity logActivity(
            User user,
            String activityType,
            String activityTitle,
            String subject,
            String documentId,
            Long referenceId,
            String status,
            Double score,
            Long timeSpentSeconds,
            String metadataJson) {
        LocalDateTime now = LocalDateTime.now();
        UserActivity activity = UserActivity.builder()
                .user(user)
                .activityType(activityType)
                .activityTitle(activityTitle)
                .subject(subject)
                .documentId(documentId)
                .referenceId(referenceId)
                .status(status)
                .score(score)
                .timeSpentSeconds(timeSpentSeconds)
                .metadataJson(metadataJson)
                .createdAt(now)
                .updatedAt(now)
                .build();
        return userActivityRepository.save(activity);
    }

    @Transactional
    public void recordTopicPerformance(User user, String subject, String topic, boolean correct) {
        if (topic == null || topic.isBlank()) {
            return;
        }
        String cleanSubject = (subject != null && !subject.isBlank()) ? subject : "General";
        TopicPerformance perf = topicPerformanceRepository
                .findByUserAndSubjectAndTopic(user, cleanSubject, topic)
                .orElseGet(() -> TopicPerformance.builder()
                        .user(user)
                        .subject(cleanSubject)
                        .topic(topic)
                        .totalAttempts(0)
                        .correctAttempts(0)
                        .accuracyPercentage(0.0)
                        .lastUpdated(LocalDateTime.now())
                        .build());

        perf.setTotalAttempts(perf.getTotalAttempts() + 1);
        if (correct) {
            perf.setCorrectAttempts(perf.getCorrectAttempts() + 1);
        }
        double accuracy = (perf.getCorrectAttempts() * 100.0) / perf.getTotalAttempts();
        perf.setAccuracyPercentage(Math.round(accuracy * 100.0) / 100.0);
        perf.setLastUpdated(LocalDateTime.now());
        topicPerformanceRepository.save(perf);
    }
}
