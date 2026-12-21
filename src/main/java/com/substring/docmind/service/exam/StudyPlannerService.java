package com.substring.docmind.service.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.StudyPlan;
import com.substring.docmind.entity.exam.StudyTask;
import com.substring.docmind.exception.ResourceNotFoundException;
import com.substring.docmind.repository.exam.StudyPlanRepository;
import com.substring.docmind.repository.exam.StudyTaskRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StudyPlannerService {

    private final StudyPlanRepository planRepository;
    private final StudyTaskRepository taskRepository;
    private final UserActivityService userActivityService;

    @Data
    public static class TaskInput {
        private String chapter;
        private String topic;
        private LocalDate targetDate;
    }

    @Transactional
    public StudyPlan createPlan(User user, String title, String subject, LocalDate examDate, Double dailyTargetHours, List<TaskInput> tasks) {
        LocalDateTime now = LocalDateTime.now();
        StudyPlan plan = StudyPlan.builder()
                .user(user)
                .title(title)
                .subject(subject)
                .examDate(examDate)
                .dailyTargetHours(dailyTargetHours != null ? dailyTargetHours : 2.0)
                .createdAt(now)
                .updatedAt(now)
                .build();

        if (tasks != null) {
            for (TaskInput t : tasks) {
                plan.getTasks().add(StudyTask.builder()
                        .studyPlan(plan)
                        .chapter(t.getChapter() != null ? t.getChapter() : "General")
                        .topic(t.getTopic())
                        .targetDate(t.getTargetDate())
                        .completed(false)
                        .build());
            }
        }

        StudyPlan saved = planRepository.save(plan);
        userActivityService.logActivity(
                user,
                "STUDY_PLAN_CREATED",
                "Created Study Plan: " + saved.getTitle(),
                subject,
                null,
                saved.getId(),
                "ACTIVE",
                null,
                null,
                null
        );
        return saved;
    }

    @Transactional
    public StudyTask toggleTask(User user, Long taskId, boolean completed) {
        StudyTask task = taskRepository.findByIdAndStudyPlanUser(taskId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Study task not found"));
        task.setCompleted(completed);
        task.setCompletedAt(completed ? LocalDateTime.now() : null);
        StudyTask saved = taskRepository.save(task);

        if (completed) {
            userActivityService.logActivity(
                    user,
                    "STUDY_TASK_COMPLETED",
                    "Completed Task: " + task.getTopic(),
                    task.getStudyPlan().getSubject(),
                    null,
                    saved.getId(),
                    "COMPLETED",
                    null,
                    null,
                    null
            );
        }
        return saved;
    }

    public List<StudyPlan> getUserPlans(User user) {
        return planRepository.findByUserOrderByExamDateAsc(user);
    }
}
