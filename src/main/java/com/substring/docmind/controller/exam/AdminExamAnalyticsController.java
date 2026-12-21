package com.substring.docmind.controller.exam;

import com.substring.docmind.dto.ApiResponse;
import com.substring.docmind.entity.Role;
import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.TopicPerformance;
import com.substring.docmind.entity.exam.UserActivity;
import com.substring.docmind.exception.ResourceNotFoundException;
import com.substring.docmind.repository.UserRepository;
import com.substring.docmind.repository.exam.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/admin/exam-analytics")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminExamAnalyticsController {

    private final UserRepository userRepository;
    private final ExamPreparationSessionRepository sessionRepository;
    private final ImportantQuestionRepository questionRepository;
    private final RevisionNoteRepository noteRepository;
    private final QuizRepository quizRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final MockTestAttemptRepository mockTestAttemptRepository;
    private final FlashcardDeckRepository flashcardDeckRepository;
    private final AnswerEvaluationRepository evaluationRepository;
    private final StudyPlanRepository studyPlanRepository;
    private final StudyTaskRepository studyTaskRepository;
    private final UserActivityRepository activityRepository;
    private final TopicPerformanceRepository topicPerformanceRepository;

    private <T> ResponseEntity<ApiResponse<T>> ok(String msg, T data) {
        return ResponseEntity.ok(ApiResponse.<T>builder()
                .success(true)
                .message(msg)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getOverview() {
        long totalStudents = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.USER)
                .count();
        return ok("Admin exam overview fetched", Map.of(
                "totalStudents", totalStudents,
                "totalExamPrepSessions", sessionRepository.count(),
                "totalQuizzesGenerated", quizRepository.count(),
                "totalQuizAttempts", quizAttemptRepository.count(),
                "totalMockTestsAttempted", mockTestAttemptRepository.count(),
                "totalFlashcardDecks", flashcardDeckRepository.count(),
                "totalAnswerEvaluations", evaluationRepository.count(),
                "totalRevisionNotes", noteRepository.count(),
                "totalStudyTasksCompleted", studyTaskRepository.countByCompletedTrue()
        ));
    }

    @GetMapping("/students")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getStudentsActivity(
            @RequestParam(required = false) String search) {
        List<User> students = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.USER)
                .filter(u -> search == null || search.isBlank()
                        || u.getUsername().toLowerCase().contains(search.toLowerCase())
                        || u.getEmail().toLowerCase().contains(search.toLowerCase()))
                .toList();

        List<Map<String, Object>> rows = students.stream().map(u -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("userId", u.getId());
            row.put("studentName", u.getUsername());
            row.put("email", u.getEmail());
            row.put("totalActivities", activityRepository.countByUser(u));
            row.put("quizzesAttempted", quizAttemptRepository.countByUser(u));
            row.put("mockTestsAttempted", mockTestAttemptRepository.countByUser(u));
            row.put("averageQuizScore", quizAttemptRepository.findAverageScoreByUser(u));
            row.put("averageMockTestScore", mockTestAttemptRepository.findAveragePercentageByUser(u));
            row.put("flashcardDecks", flashcardDeckRepository.countByUser(u));
            row.put("revisionNotes", noteRepository.countByUser(u));
            row.put("lastActive", activityRepository.findFirstByUserOrderByCreatedAtDesc(u)
                    .map(UserActivity::getCreatedAt).orElse(null));
            return row;
        }).toList();

        return ok("Student activity table fetched", rows);
    }

    @GetMapping("/students/{userId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStudentDetails(@PathVariable Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("student", Map.of(
                "id", user.getId(),
                "username", user.getUsername(),
                "email", user.getEmail(),
                "role", user.getRole()
        ));
        details.put("activities", activityRepository.findByUserOrderByCreatedAtDesc(user));
        details.put("sessions", sessionRepository.findByUserOrderByCreatedAtDesc(user));
        details.put("importantQuestions", questionRepository.findByUserAndSavedTrueOrderByCreatedAtDesc(user));
        details.put("revisionNotes", noteRepository.findByUserOrderByCreatedAtDesc(user, PageRequest.of(0, 50)).getContent());
        details.put("quizAttempts", quizAttemptRepository.findByUserOrderByAttemptedAtDesc(user));
        details.put("mockTestAttempts", mockTestAttemptRepository.findByUserOrderByStartedAtDesc(user));
        details.put("flashcardDecks", flashcardDeckRepository.findByUserOrderByCreatedAtDesc(user, PageRequest.of(0, 50)).getContent());
        details.put("evaluations", evaluationRepository.findByUserOrderByCreatedAtDesc(user));
        details.put("studyPlans", studyPlanRepository.findByUserOrderByExamDateAsc(user));
        details.put("topicPerformances", topicPerformanceRepository.findByUserOrderByAccuracyPercentageAsc(user));
        return ok("Student details fetched", details);
    }

    @GetMapping("/students/{userId}/activities")
    public ResponseEntity<ApiResponse<List<UserActivity>>> getStudentActivities(@PathVariable Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        return ok("Student activities fetched", activityRepository.findByUserOrderByCreatedAtDesc(user));
    }

    @GetMapping("/activities")
    public ResponseEntity<ApiResponse<org.springframework.data.domain.Page<UserActivity>>> getAllActivities(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ok("All activities fetched", activityRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size)));
    }

    @GetMapping("/performance")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getPerformanceAnalytics(
            @RequestParam(defaultValue = "30") int days) {
        LocalDateTime end = LocalDateTime.now();
        LocalDateTime start = end.minusDays(days);
        List<UserActivity> recent = activityRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(start, end);

        Map<LocalDate, Long> dailyCounts = recent.stream()
                .collect(Collectors.groupingBy(a -> a.getCreatedAt().toLocalDate(), TreeMap::new, Collectors.counting()));

        return ok("Performance analytics fetched", Map.of(
                "dailyActivity", dailyCounts,
                "totalInPeriod", recent.size()
        ));
    }

    @GetMapping("/subjects")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getSubjectAnalytics() {
        Map<String, Long> bySubject = activityRepository.findAll().stream()
                .filter(a -> a.getSubject() != null && !a.getSubject().isBlank())
                .collect(Collectors.groupingBy(UserActivity::getSubject, Collectors.counting()));
        return ok("Subject analytics fetched", bySubject);
    }

    @GetMapping("/topics")
    public ResponseEntity<ApiResponse<List<TopicPerformance>>> getDifficultTopics() {
        List<TopicPerformance> weak = topicPerformanceRepository.findAll().stream()
                .sorted(Comparator.comparingDouble(TopicPerformance::getAccuracyPercentage))
                .limit(20)
                .toList();
        return ok("Difficult topics fetched", weak);
    }
}
