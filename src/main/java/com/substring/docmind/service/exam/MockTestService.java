package com.substring.docmind.service.exam;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.MockTest;
import com.substring.docmind.entity.exam.MockTestAnswer;
import com.substring.docmind.entity.exam.MockTestAttempt;
import com.substring.docmind.exception.ResourceNotFoundException;
import com.substring.docmind.repository.exam.MockTestAttemptRepository;
import com.substring.docmind.repository.exam.MockTestRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MockTestService {

    private final MockTestRepository mockTestRepository;
    private final MockTestAttemptRepository attemptRepository;
    private final ExamAiService examAiService;
    private final UserActivityService userActivityService;
    private final ObjectMapper objectMapper;

    @Data
    public static class MockQuestionItem {
        private Integer index;
        private String type; // MCQ or DESCRIPTIVE
        private String questionText;
        private List<String> options;
        private Integer correctOptionIndex;
        private String referenceAnswer;
        private String explanation;
        private Integer marks;
        private String topic;
    }

    @Data
    public static class GeneratedMockTest {
        private String title;
        private List<MockQuestionItem> questions;
    }

    @Data
    public static class SubmittedMockAnswer {
        private Integer questionIndex;
        private Integer selectedOptionIndex;
        private String descriptiveAnswer;
        private boolean markedForReview;
    }

    @Transactional
    public MockTest generateMockTest(User user, String documentId, String subject, int durationMinutes, int totalMarks, int mcqCount, int descriptiveCount) {
        ExamAiService.RagContext rag = examAiService.retrieveUserContext(subject, documentId, user, 8);

        String prompt = String.format("""
                Create a complete exam-style mock test for:
                Subject: %s
                Total Marks: %d
                Duration: %d minutes
                Number of MCQ questions: %d
                Number of Descriptive questions: %d

                Document Context:
                %s

                Requirements:
                - Distribute marks so they sum to approximately %d.
                - For MCQ: include 4 options, correctOptionIndex (0-3), explanation, marks, topic.
                - For DESCRIPTIVE: include referenceAnswer, explanation, marks, topic.
                - Return JSON with schema:
                  {
                    "title": "...",
                    "questions": [
                      {
                        "index": 0,
                        "type": "MCQ",
                        "questionText": "...",
                        "options": ["A", "B", "C", "D"],
                        "correctOptionIndex": 0,
                        "referenceAnswer": "",
                        "explanation": "...",
                        "marks": 2,
                        "topic": "..."
                      }
                    ]
                  }
                """, subject, totalMarks, durationMinutes, mcqCount, descriptiveCount, rag.contextText(), totalMarks);

        GeneratedMockTest generated = examAiService.generateJson(prompt, GeneratedMockTest.class);
        String questionsJson = "[]";
        int computedTotalMarks = 0;
        if (generated.getQuestions() != null) {
            for (int i = 0; i < generated.getQuestions().size(); i++) {
                MockQuestionItem q = generated.getQuestions().get(i);
                q.setIndex(i);
                if (q.getMarks() == null || q.getMarks() <= 0) {
                    q.setMarks("DESCRIPTIVE".equalsIgnoreCase(q.getType()) ? 5 : 2);
                }
                computedTotalMarks += q.getMarks();
            }
            try {
                questionsJson = objectMapper.writeValueAsString(generated.getQuestions());
            } catch (JsonProcessingException ignored) {
            }
        }

        MockTest mockTest = MockTest.builder()
                .user(user)
                .documentId(documentId)
                .title(generated.getTitle() != null ? generated.getTitle() : subject + " Mock Test")
                .subject(subject)
                .durationMinutes(durationMinutes)
                .totalMarks(computedTotalMarks > 0 ? computedTotalMarks : totalMarks)
                .questionsJson(questionsJson)
                .createdAt(LocalDateTime.now())
                .build();

        return mockTestRepository.save(mockTest);
    }

    @Transactional
    public MockTestAttempt startAttempt(User user, Long mockTestId) {
        MockTest mockTest = mockTestRepository.findByIdAndUser(mockTestId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Mock test not found"));

        MockTestAttempt attempt = MockTestAttempt.builder()
                .user(user)
                .mockTest(mockTest)
                .status("IN_PROGRESS")
                .obtainedMarks(0.0)
                .totalMarks(mockTest.getTotalMarks())
                .timeSpentSeconds(0L)
                .startedAt(LocalDateTime.now())
                .build();

        MockTestAttempt saved = attemptRepository.save(attempt);
        userActivityService.logActivity(
                user,
                "MOCK_TEST_STARTED",
                "Started Mock Test: " + mockTest.getTitle(),
                mockTest.getSubject(),
                mockTest.getDocumentId(),
                saved.getId(),
                "IN_PROGRESS",
                null,
                null,
                null
        );
        return saved;
    }

    @Transactional
    public MockTestAttempt submitAttempt(User user, Long attemptId, List<SubmittedMockAnswer> submittedAnswers, Long timeSpentSeconds, boolean timedOut) {
        MockTestAttempt attempt = attemptRepository.findByIdAndUser(attemptId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Mock test attempt not found"));

        List<MockQuestionItem> questions = parseQuestions(attempt.getMockTest().getQuestionsJson());
        double totalObtained = 0.0;
        attempt.getAnswers().clear();

        for (MockQuestionItem q : questions) {
            SubmittedMockAnswer sub = submittedAnswers != null
                    ? submittedAnswers.stream().filter(a -> q.getIndex().equals(a.getQuestionIndex())).findFirst().orElse(null)
                    : null;

            double marksAwarded = 0.0;
            String feedback = q.getExplanation();
            boolean isCorrect = false;

            if ("MCQ".equalsIgnoreCase(q.getType())) {
                if (sub != null && sub.getSelectedOptionIndex() != null && sub.getSelectedOptionIndex().equals(q.getCorrectOptionIndex())) {
                    marksAwarded = q.getMarks();
                    isCorrect = true;
                }
            } else {
                if (sub != null && sub.getDescriptiveAnswer() != null && !sub.getDescriptiveAnswer().isBlank()) {
                    int len = sub.getDescriptiveAnswer().trim().length();
                    double ratio = len >= 120 ? 0.8 : (len >= 50 ? 0.5 : 0.25);
                    marksAwarded = Math.round(q.getMarks() * ratio * 100.0) / 100.0;
                    isCorrect = ratio >= 0.5;
                    feedback = "AI-based estimated marks. Reference: " + (q.getReferenceAnswer() != null ? q.getReferenceAnswer() : "");
                }
            }

            totalObtained += marksAwarded;
            userActivityService.recordTopicPerformance(user, attempt.getMockTest().getSubject(), q.getTopic(), isCorrect);

            MockTestAnswer ans = MockTestAnswer.builder()
                    .attempt(attempt)
                    .questionIndex(q.getIndex())
                    .questionType(q.getType())
                    .selectedOptionIndex(sub != null ? sub.getSelectedOptionIndex() : null)
                    .descriptiveAnswer(sub != null ? sub.getDescriptiveAnswer() : null)
                    .markedForReview(sub != null && sub.isMarkedForReview())
                    .marksAwarded(marksAwarded)
                    .maxMarks(q.getMarks())
                    .feedback(feedback)
                    .build();
            attempt.getAnswers().add(ans);
        }

        String finalStatus = timedOut ? "TIMED_OUT" : "COMPLETED";
        attempt.setStatus(finalStatus);
        attempt.setObtainedMarks(Math.round(totalObtained * 100.0) / 100.0);
        attempt.setTimeSpentSeconds(timeSpentSeconds);
        attempt.setSubmittedAt(LocalDateTime.now());

        MockTestAttempt saved = attemptRepository.save(attempt);
        double pct = attempt.getTotalMarks() > 0 ? Math.round((attempt.getObtainedMarks() * 100.0 / attempt.getTotalMarks()) * 100.0) / 100.0 : 0.0;

        userActivityService.logActivity(
                user,
                timedOut ? "MOCK_TEST_TIMED_OUT" : "MOCK_TEST_COMPLETED",
                (timedOut ? "Timed Out Mock Test: " : "Completed Mock Test: ") + attempt.getMockTest().getTitle(),
                attempt.getMockTest().getSubject(),
                attempt.getMockTest().getDocumentId(),
                saved.getId(),
                finalStatus,
                pct,
                timeSpentSeconds,
                null
        );
        return saved;
    }

    private List<MockQuestionItem> parseQuestions(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    public Page<MockTest> getUserMockTests(User user, Pageable pageable) {
        return mockTestRepository.findByUserOrderByCreatedAtDesc(user, pageable);
    }

    public List<MockTestAttempt> getUserAttempts(User user) {
        return attemptRepository.findByUserOrderByStartedAtDesc(user);
    }
}
