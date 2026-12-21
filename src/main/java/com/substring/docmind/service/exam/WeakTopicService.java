package com.substring.docmind.service.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.TopicPerformance;
import com.substring.docmind.repository.exam.TopicPerformanceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class WeakTopicService {

    private final TopicPerformanceRepository topicPerformanceRepository;
    private final UserActivityService userActivityService;

    public Map<String, Object> analyzeWeakTopics(User user) {
        List<TopicPerformance> all = topicPerformanceRepository.findByUserOrderByAccuracyPercentageAsc(user);
        List<TopicPerformance> weak = all.stream().filter(t -> t.getAccuracyPercentage() < 60.0).toList();
        List<TopicPerformance> strong = all.stream().filter(t -> t.getAccuracyPercentage() >= 60.0).toList();

        if (!weak.isEmpty()) {
            userActivityService.logActivity(
                    user,
                    "WEAK_TOPICS_ANALYZED",
                    "Identified " + weak.size() + " weak topic(s)",
                    weak.get(0).getSubject(),
                    null,
                    null,
                    "COMPLETED",
                    null,
                    null,
                    null
            );
        }

        return Map.of(
                "weakTopics", weak,
                "strongTopics", strong,
                "allTopics", all
        );
    }
}
