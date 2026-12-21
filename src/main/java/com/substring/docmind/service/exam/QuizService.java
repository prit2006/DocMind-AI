package com.substring.docmind.service.exam;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.Quiz;
import com.substring.docmind.entity.exam.QuizAttempt;
import com.substring.docmind.entity.exam.QuizQuestion;
import com.substring.docmind.exception.ResourceNotFoundException;
import com.substring.docmind.repository.exam.QuizAttemptRepository;
import com.substring.docmind.repository.exam.QuizRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class QuizService {

    private final QuizRepository quizRepository;
    private final QuizAttemptRepository attemptRepository;
    private final ExamAiService examAiService;
    private final UserActivityService userActivityService;
    private final ObjectMapper objectMapper;

    @Data
    public static class GeneratedQuiz {
        private String title;
        private List<GeneratedQuizQuestion> questions;
    }

    @Data
    public static class GeneratedQuizQuestion {
        private String questionText;
        private List<String> options;
        private Integer correctOptionIndex;
        private String explanation;
        private String topic;
    }

    @Transactional
    public Quiz generateQuiz(User user, String documentId, String subject, String topic, String difficulty, int numQuestions) {
        int safeCount = Math.min(Math.max(numQuestions, 1), 20);
        String query = subject + (topic != null ? " " + topic : "");
        ExamAiService.RagContext rag = examAiService.retrieveUserContext(query, documentId, user, 6);

        String prompt = String.format("""
                Generate a %d-question multiple-choice quiz from the document context below.
                Subject: %s
                Topic: %s
                Difficulty: %s

                Document Context:
                %s

                Requirements:
                - Each question must have exactly 4 options.
                - Include correctOptionIndex (0 to 3), explanation, and topic.
                - Return JSON with schema:
                  {
                    "title": "...",
                    "questions": [
                      {
                        "questionText": "...",
                        "options": ["A", "B", "C", "D"],
                        "correctOptionIndex": 0,
                        "explanation": "...",
                        "topic": "..."
                      }
                    ]
                  }
                """, safeCount, subject, topic != null ? topic : "General", difficulty, rag.contextText());

        GeneratedQuiz generated = examAiService.generateJson(prompt, GeneratedQuiz.class);
        Quiz quiz = Quiz.builder()
                .user(user)
                .documentId(documentId)
                .title(generated.getTitle() != null ? generated.getTitle() : subject + " Quiz")
                .subject(subject)
                .topic(topic)
                .difficulty(difficulty)
                .totalQuestions(generated.getQuestions() != null ? generated.getQuestions().size() : 0)
                .createdAt(LocalDateTime.now())
                .build();

        if (generated.getQuestions() != null) {
            for (GeneratedQuizQuestion item : generated.getQuestions()) {
                if (item.getQuestionText() == null || item.getOptions() == null || item.getOptions().size() < 2) {
                    continue;
                }
                int correctIdx = (item.getCorrectOptionIndex() != null && item.getCorrectOptionIndex() >= 0 && item.getCorrectOptionIndex() < item.getOptions().size())
                        ? item.getCorrectOptionIndex() : 0;
                try {
                    QuizQuestion q = QuizQuestion.builder()
                            .quiz(quiz)
                            .questionText(item.getQuestionText())
                            .optionsJson(objectMapper.writeValueAsString(item.getOptions()))
                            .correctOptionIndex(correctIdx)
                            .explanation(item.getExplanation())
                            .topic(item.getTopic() != null ? item.getTopic() : topic)
                            .build();
                    quiz.getQuestions().add(q);
                } catch (JsonProcessingException ignored) {
                }
            }
        }
        quiz.setTotalQuestions(quiz.getQuestions().size());
        Quiz saved = quizRepository.save(quiz);

        userActivityService.logActivity(
                user,
                "QUIZ_CREATED",
                "Created Quiz: " + saved.getTitle(),
                subject,
                documentId,
                saved.getId(),
                "COMPLETED",
                null,
                null,
                null
        );
        return saved;
    }

    @Transactional
    public QuizAttempt submitAttempt(User user, Long quizId, Map<Long, Integer> selectedAnswers, Long timeSpentSeconds) {
        Quiz quiz = quizRepository.findByIdAndUser(quizId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));

        int total = quiz.getQuestions().size();
        int correct = 0;

        for (QuizQuestion q : quiz.getQuestions()) {
            Integer selected = selectedAnswers != null ? selectedAnswers.get(q.getId()) : null;
            boolean isCorrect = selected != null && selected.equals(q.getCorrectOptionIndex());
            if (isCorrect) {
                correct++;
            }
            userActivityService.recordTopicPerformance(user, quiz.getSubject(), q.getTopic(), isCorrect);
        }

        double score = total > 0 ? Math.round((correct * 100.0 / total) * 100.0) / 100.0 : 0.0;
        String answersJson = "{}";
        try {
            answersJson = objectMapper.writeValueAsString(selectedAnswers != null ? selectedAnswers : Map.of());
        } catch (JsonProcessingException ignored) {
        }

        QuizAttempt attempt = QuizAttempt.builder()
                .user(user)
                .quiz(quiz)
                .score(score)
                .totalQuestions(total)
                .correctCount(correct)
                .timeSpentSeconds(timeSpentSeconds)
                .answersJson(answersJson)
                .status("COMPLETED")
                .attemptedAt(LocalDateTime.now())
                .build();

        QuizAttempt saved = attemptRepository.save(attempt);
        userActivityService.logActivity(
                user,
                "QUIZ_ATTEMPTED",
                "Attempted Quiz: " + quiz.getTitle(),
                quiz.getSubject(),
                quiz.getDocumentId(),
                saved.getId(),
                "COMPLETED",
                score,
                timeSpentSeconds,
                null
        );
        return saved;
    }

    public Page<Quiz> getUserQuizzes(User user, Pageable pageable) {
        return quizRepository.findByUserOrderByCreatedAtDesc(user, pageable);
    }

    public Quiz getQuiz(Long id, User user) {
        return quizRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));
    }

    public List<QuizAttempt> getUserAttempts(User user) {
        return attemptRepository.findByUserOrderByAttemptedAtDesc(user);
    }
}
