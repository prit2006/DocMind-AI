package com.substring.docmind.controller.exam;

import com.substring.docmind.dto.ApiResponse;
import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.*;
import com.substring.docmind.repository.exam.*;
import com.substring.docmind.service.exam.*;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/exam-prep")
@RequiredArgsConstructor
public class ExamPrepController {

    private final ExamPrepSessionService sessionService;
    private final ImportantQuestionService questionService;
    private final RevisionNoteService noteService;
    private final QuizService quizService;
    private final MockTestService mockTestService;
    private final FlashcardService flashcardService;
    private final AnswerEvaluationService evaluationService;
    private final StudyPlannerService studyPlannerService;
    private final WeakTopicService weakTopicService;
    private final UserActivityRepository activityRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final MockTestAttemptRepository mockTestAttemptRepository;
    private final StudyTaskRepository studyTaskRepository;
    private final ExamPreparationSessionRepository sessionRepository;
    private final ImportantQuestionRepository questionRepository;
    private final RevisionNoteRepository noteRepository;
    private final QuizRepository quizRepository;
    private final MockTestRepository mockTestRepository;
    private final FlashcardDeckRepository flashcardDeckRepository;
    private final AnswerEvaluationRepository evaluationRepository;
    private final StudyPlanRepository studyPlanRepository;

    private User currentUser(Authentication auth) {
        return (User) auth.getPrincipal();
    }

    private <T> ResponseEntity<ApiResponse<T>> ok(String msg, T data) {
        return ResponseEntity.ok(ApiResponse.<T>builder()
                .success(true)
                .message(msg)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build());
    }

    // --- A. AI Exam Prep Sessions ---
    @Data
    public static class SessionRequest {
        private String documentId;
        private String subject;
        private String chapter;
        private String difficulty = "MEDIUM";
    }

    @PostMapping("/sessions")
    public ResponseEntity<ApiResponse<ExamPreparationSession>> generateSession(
            @RequestBody SessionRequest req, Authentication auth) {
        return ok("Exam preparation session generated",
                sessionService.generateSession(currentUser(auth), req.getDocumentId(), req.getSubject(), req.getChapter(), req.getDifficulty()));
    }

    @GetMapping("/sessions")
    public ResponseEntity<ApiResponse<Page<ExamPreparationSession>>> getSessions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication auth) {
        return ok("Sessions fetched", sessionService.getUserSessions(currentUser(auth), PageRequest.of(page, size)));
    }

    @GetMapping("/sessions/{id}")
    public ResponseEntity<ApiResponse<ExamPreparationSession>> getSession(@PathVariable Long id, Authentication auth) {
        return ok("Session fetched", sessionService.getSession(id, currentUser(auth)));
    }

    // --- B. Important Questions ---
    @Data
    public static class ImportantQuestionRequest {
        private String documentId;
        private String subject;
        private String chapter;
        private Integer marks = 4;
        private String questionType = "SHORT";
        private String difficulty = "MEDIUM";
        private int count = 5;
    }

    @PostMapping("/important-questions")
    public ResponseEntity<ApiResponse<List<ImportantQuestion>>> generateImportantQuestions(
            @RequestBody ImportantQuestionRequest req, Authentication auth) {
        return ok("Important questions generated",
                questionService.generateQuestions(currentUser(auth), req.getDocumentId(), req.getSubject(), req.getChapter(),
                        req.getMarks(), req.getQuestionType(), req.getDifficulty(), req.getCount()));
    }

    @GetMapping("/important-questions")
    public ResponseEntity<ApiResponse<Page<ImportantQuestion>>> getImportantQuestions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication auth) {
        return ok("Important questions fetched", questionService.getUserQuestions(currentUser(auth), PageRequest.of(page, size)));
    }

    @PatchMapping("/important-questions/{id}/save")
    public ResponseEntity<ApiResponse<ImportantQuestion>> toggleSaveQuestion(
            @PathVariable Long id, @RequestParam boolean saved, Authentication auth) {
        return ok("Question updated", questionService.toggleSave(id, currentUser(auth), saved));
    }

    // --- C & H. Revision Notes & Last-Minute Revision ---
    @Data
    public static class RevisionNoteRequest {
        private String documentId;
        private String subject;
        private String chapter;
        private String topic;
        private String noteType = "QUICK_REVISION";
    }

    @PostMapping("/revision-notes")
    public ResponseEntity<ApiResponse<RevisionNote>> generateNote(
            @RequestBody RevisionNoteRequest req, Authentication auth) {
        return ok("Revision notes generated",
                noteService.generateNote(currentUser(auth), req.getDocumentId(), req.getSubject(), req.getChapter(), req.getTopic(), req.getNoteType()));
    }

    @GetMapping("/revision-notes")
    public ResponseEntity<ApiResponse<Page<RevisionNote>>> getNotes(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication auth) {
        return ok("Revision notes fetched", noteService.getUserNotes(currentUser(auth), PageRequest.of(page, size)));
    }

    // --- D. AI Quiz Generator ---
    @Data
    public static class QuizRequest {
        private String documentId;
        private String subject;
        private String topic;
        private String difficulty = "MEDIUM";
        private int numQuestions = 5;
    }

    @Data
    public static class QuizAttemptRequest {
        private Map<Long, Integer> selectedAnswers;
        private Long timeSpentSeconds;
    }

    @PostMapping("/quizzes")
    public ResponseEntity<ApiResponse<Quiz>> generateQuiz(@RequestBody QuizRequest req, Authentication auth) {
        return ok("Quiz generated",
                quizService.generateQuiz(currentUser(auth), req.getDocumentId(), req.getSubject(), req.getTopic(), req.getDifficulty(), req.getNumQuestions()));
    }

    @GetMapping("/quizzes")
    public ResponseEntity<ApiResponse<Page<Quiz>>> getQuizzes(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication auth) {
        return ok("Quizzes fetched", quizService.getUserQuizzes(currentUser(auth), PageRequest.of(page, size)));
    }

    @GetMapping("/quizzes/{id}")
    public ResponseEntity<ApiResponse<Quiz>> getQuiz(@PathVariable Long id, Authentication auth) {
        return ok("Quiz fetched", quizService.getQuiz(id, currentUser(auth)));
    }

    @PostMapping("/quizzes/{id}/attempts")
    public ResponseEntity<ApiResponse<QuizAttempt>> submitQuizAttempt(
            @PathVariable Long id, @RequestBody QuizAttemptRequest req, Authentication auth) {
        return ok("Quiz attempt submitted",
                quizService.submitAttempt(currentUser(auth), id, req.getSelectedAnswers(), req.getTimeSpentSeconds()));
    }

    @GetMapping("/quizzes/attempts")
    public ResponseEntity<ApiResponse<List<QuizAttempt>>> getQuizAttempts(Authentication auth) {
        return ok("Quiz attempts fetched", quizService.getUserAttempts(currentUser(auth)));
    }

    // --- E. Mock Test Engine ---
    @Data
    public static class MockTestRequest {
        private String documentId;
        private String subject;
        private int durationMinutes = 30;
        private int totalMarks = 20;
        private int mcqCount = 5;
        private int descriptiveCount = 2;
    }

    @Data
    public static class MockTestSubmitRequest {
        private List<MockTestService.SubmittedMockAnswer> answers;
        private Long timeSpentSeconds;
        private boolean timedOut;
    }

    @PostMapping("/mock-tests")
    public ResponseEntity<ApiResponse<MockTest>> generateMockTest(@RequestBody MockTestRequest req, Authentication auth) {
        return ok("Mock test generated",
                mockTestService.generateMockTest(currentUser(auth), req.getDocumentId(), req.getSubject(),
                        req.getDurationMinutes(), req.getTotalMarks(), req.getMcqCount(), req.getDescriptiveCount()));
    }

    @GetMapping("/mock-tests")
    public ResponseEntity<ApiResponse<Page<MockTest>>> getMockTests(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication auth) {
        return ok("Mock tests fetched", mockTestService.getUserMockTests(currentUser(auth), PageRequest.of(page, size)));
    }

    @PostMapping("/mock-tests/{id}/start")
    public ResponseEntity<ApiResponse<MockTestAttempt>> startMockTest(@PathVariable Long id, Authentication auth) {
        return ok("Mock test started", mockTestService.startAttempt(currentUser(auth), id));
    }

    @PostMapping("/mock-tests/attempts/{attemptId}/submit")
    public ResponseEntity<ApiResponse<MockTestAttempt>> submitMockTest(
            @PathVariable Long attemptId, @RequestBody MockTestSubmitRequest req, Authentication auth) {
        return ok("Mock test submitted",
                mockTestService.submitAttempt(currentUser(auth), attemptId, req.getAnswers(), req.getTimeSpentSeconds(), req.isTimedOut()));
    }

    @GetMapping("/mock-tests/attempts")
    public ResponseEntity<ApiResponse<List<MockTestAttempt>>> getMockTestAttempts(Authentication auth) {
        return ok("Mock test attempts fetched", mockTestService.getUserAttempts(currentUser(auth)));
    }

    // --- F. Flashcards ---
    @Data
    public static class FlashcardRequest {
        private String documentId;
        private String subject;
        private String topic;
        private int count = 10;
    }

    @PostMapping("/flashcards")
    public ResponseEntity<ApiResponse<FlashcardDeck>> generateFlashcards(@RequestBody FlashcardRequest req, Authentication auth) {
        return ok("Flashcard deck generated",
                flashcardService.generateDeck(currentUser(auth), req.getDocumentId(), req.getSubject(), req.getTopic(), req.getCount()));
    }

    @GetMapping("/flashcards")
    public ResponseEntity<ApiResponse<Page<FlashcardDeck>>> getFlashcardDecks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication auth) {
        return ok("Flashcard decks fetched", flashcardService.getUserDecks(currentUser(auth), PageRequest.of(page, size)));
    }

    @PatchMapping("/flashcards/cards/{cardId}")
    public ResponseEntity<ApiResponse<Flashcard>> updateFlashcardProgress(
            @PathVariable Long cardId, @RequestParam boolean known, Authentication auth) {
        return ok("Flashcard updated", flashcardService.updateCardProgress(currentUser(auth), cardId, known));
    }

    // --- G. Answer Evaluator ---
    @Data
    public static class EvaluationRequest {
        private String documentId;
        private String subject;
        private String questionText;
        private String studentAnswer;
        private int maxMarks = 10;
    }

    @PostMapping("/evaluations")
    public ResponseEntity<ApiResponse<AnswerEvaluation>> evaluateAnswer(@RequestBody EvaluationRequest req, Authentication auth) {
        return ok("Answer evaluated",
                evaluationService.evaluateAnswer(currentUser(auth), req.getDocumentId(), req.getSubject(),
                        req.getQuestionText(), req.getStudentAnswer(), req.getMaxMarks()));
    }

    @GetMapping("/evaluations")
    public ResponseEntity<ApiResponse<Page<AnswerEvaluation>>> getEvaluations(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication auth) {
        return ok("Evaluations fetched", evaluationService.getUserEvaluations(currentUser(auth), PageRequest.of(page, size)));
    }

    // --- I. Study Planner ---
    @Data
    public static class StudyPlanRequest {
        private String title;
        private String subject;
        private LocalDate examDate;
        private Double dailyTargetHours = 2.0;
        private List<StudyPlannerService.TaskInput> tasks;
    }

    @PostMapping("/study-plans")
    public ResponseEntity<ApiResponse<StudyPlan>> createStudyPlan(@RequestBody StudyPlanRequest req, Authentication auth) {
        return ok("Study plan created",
                studyPlannerService.createPlan(currentUser(auth), req.getTitle(), req.getSubject(), req.getExamDate(), req.getDailyTargetHours(), req.getTasks()));
    }

    @GetMapping("/study-plans")
    public ResponseEntity<ApiResponse<List<StudyPlan>>> getStudyPlans(Authentication auth) {
        return ok("Study plans fetched", studyPlannerService.getUserPlans(currentUser(auth)));
    }

    @PatchMapping("/study-plans/tasks/{taskId}")
    public ResponseEntity<ApiResponse<StudyTask>> toggleStudyTask(
            @PathVariable Long taskId, @RequestParam boolean completed, Authentication auth) {
        return ok("Study task updated", studyPlannerService.toggleTask(currentUser(auth), taskId, completed));
    }

    // --- J. Weak Topics ---
    @GetMapping("/weak-topics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getWeakTopics(Authentication auth) {
        return ok("Weak topics analyzed", weakTopicService.analyzeWeakTopics(currentUser(auth)));
    }

    // --- Activities & Student Dashboard ---
    @GetMapping("/activities")
    public ResponseEntity<ApiResponse<Page<UserActivity>>> getActivities(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication auth) {
        return ok("Activities fetched", activityRepository.findByUserOrderByCreatedAtDesc(currentUser(auth), PageRequest.of(page, size)));
    }

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboard(Authentication auth) {
        User user = currentUser(auth);
        return ok("Dashboard stats fetched", Map.of(
                "totalActivities", activityRepository.countByUser(user),
                "quizzesAttempted", quizAttemptRepository.countByUser(user),
                "averageQuizScore", quizAttemptRepository.findAverageScoreByUser(user),
                "mockTestsAttempted", mockTestAttemptRepository.countByUser(user),
                "averageMockTestScore", mockTestAttemptRepository.findAveragePercentageByUser(user),
                "completedStudyTasks", studyTaskRepository.countByStudyPlanUserAndCompletedTrue(user)
        ));
    }

    // --- Delete Endpoints (User-Scoped) ---
    @org.springframework.transaction.annotation.Transactional
    @DeleteMapping("/sessions/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteSession(@PathVariable Long id, Authentication auth) {
        User user = currentUser(auth);
        sessionRepository.findByIdAndUser(id, user).ifPresent(s -> {
            activityRepository.deleteByUserAndActivityTypeInAndReferenceId(user, List.of("EXAM_PREP_GENERATED"), s.getId());
            sessionRepository.delete(s);
        });
        return ok("Session deleted", null);
    }

    @org.springframework.transaction.annotation.Transactional
    @DeleteMapping("/important-questions/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteImportantQuestion(@PathVariable Long id, Authentication auth) {
        User user = currentUser(auth);
        questionRepository.findByIdAndUser(id, user).ifPresent(q -> {
            activityRepository.deleteByUserAndActivityTypeInAndReferenceId(user, List.of("IMPORTANT_QUESTIONS_GENERATED"), q.getId());
            questionRepository.delete(q);
        });
        return ok("Question deleted", null);
    }

    @org.springframework.transaction.annotation.Transactional
    @DeleteMapping("/revision-notes/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteRevisionNote(@PathVariable Long id, Authentication auth) {
        User user = currentUser(auth);
        noteRepository.findByIdAndUser(id, user).ifPresent(n -> {
            activityRepository.deleteByUserAndActivityTypeInAndReferenceId(user, List.of("REVISION_NOTES_GENERATED"), n.getId());
            noteRepository.delete(n);
        });
        return ok("Revision note deleted", null);
    }

    @org.springframework.transaction.annotation.Transactional
    @DeleteMapping("/quizzes/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteQuiz(@PathVariable Long id, Authentication auth) {
        User user = currentUser(auth);
        quizRepository.findByIdAndUser(id, user).ifPresent(q -> {
            activityRepository.deleteByUserAndActivityTypeInAndReferenceId(user, List.of("QUIZ_CREATED", "QUIZ_ATTEMPTED"), q.getId());
            quizAttemptRepository.deleteByQuizId(q.getId());
            quizRepository.delete(q);
        });
        return ok("Quiz deleted", null);
    }

    @org.springframework.transaction.annotation.Transactional
    @DeleteMapping("/mock-tests/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteMockTest(@PathVariable Long id, Authentication auth) {
        User user = currentUser(auth);
        mockTestRepository.findByIdAndUser(id, user).ifPresent(mt -> {
            activityRepository.deleteByUserAndActivityTypeInAndReferenceId(user, List.of("MOCK_TEST_STARTED", "MOCK_TEST_COMPLETED", "MOCK_TEST_TIMED_OUT"), mt.getId());
            mockTestAttemptRepository.deleteByMockTestId(mt.getId());
            mockTestRepository.delete(mt);
        });
        return ok("Mock test deleted", null);
    }

    @org.springframework.transaction.annotation.Transactional
    @DeleteMapping("/flashcards/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteFlashcardDeck(@PathVariable Long id, Authentication auth) {
        User user = currentUser(auth);
        flashcardDeckRepository.findByIdAndUser(id, user).ifPresent(dk -> {
            activityRepository.deleteByUserAndActivityTypeInAndReferenceId(user, List.of("FLASHCARDS_GENERATED", "FLASHCARDS_REVISED"), dk.getId());
            flashcardDeckRepository.delete(dk);
        });
        return ok("Flashcard deck deleted", null);
    }

    @org.springframework.transaction.annotation.Transactional
    @DeleteMapping("/evaluations/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteEvaluation(@PathVariable Long id, Authentication auth) {
        User user = currentUser(auth);
        evaluationRepository.findByIdAndUser(id, user).ifPresent(ev -> {
            activityRepository.deleteByUserAndActivityTypeInAndReferenceId(user, List.of("ANSWER_EVALUATED"), ev.getId());
            evaluationRepository.delete(ev);
        });
        return ok("Evaluation deleted", null);
    }

    @org.springframework.transaction.annotation.Transactional
    @DeleteMapping("/study-plans/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteStudyPlan(@PathVariable Long id, Authentication auth) {
        User user = currentUser(auth);
        studyPlanRepository.findByIdAndUser(id, user).ifPresent(sp -> {
            activityRepository.deleteByUserAndActivityTypeInAndReferenceId(user, List.of("STUDY_PLAN_CREATED"), sp.getId());
            studyPlanRepository.delete(sp);
        });
        return ok("Study plan deleted", null);
    }

    @DeleteMapping("/activities/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteActivity(@PathVariable Long id, Authentication auth) {
        activityRepository.findByIdAndUser(id, currentUser(auth)).ifPresent(activityRepository::delete);
        return ok("Activity deleted", null);
    }
}
