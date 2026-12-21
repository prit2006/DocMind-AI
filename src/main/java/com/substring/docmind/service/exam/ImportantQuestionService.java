package com.substring.docmind.service.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.ImportantQuestion;
import com.substring.docmind.exception.ResourceNotFoundException;
import com.substring.docmind.repository.exam.ImportantQuestionRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ImportantQuestionService {

    private final ImportantQuestionRepository questionRepository;
    private final ExamAiService examAiService;
    private final UserActivityService userActivityService;

    @Data
    public static class GeneratedQuestionList {
        private List<GeneratedQuestionItem> questions;
    }

    @Data
    public static class GeneratedQuestionItem {
        private String questionText;
        private String answerText;
        private Integer marks;
        private String questionType;
    }

    @Transactional
    public List<ImportantQuestion> generateQuestions(
            User user, String documentId, String subject, String chapter,
            Integer marks, String questionType, String difficulty, int count) {

        int safeCount = Math.min(Math.max(count, 1), 15);
        int safeMarks = (marks != null && List.of(2, 4, 7, 10).contains(marks)) ? marks : 4;
        String safeType = (questionType != null && !questionType.isBlank()) ? questionType : (safeMarks <= 4 ? "SHORT" : "LONG");

        String query = subject + (chapter != null ? " " + chapter : "");
        ExamAiService.RagContext rag = examAiService.retrieveUserContext(query, documentId, user, 6);

        String prompt = String.format("""
                Generate %d unique, important exam questions from the document context below.
                Subject: %s
                Chapter: %s
                Marks per question: %d
                Question type: %s
                Difficulty: %s

                Document Context:
                %s

                Requirements:
                - Write answers in simple, clear English suitable for %d-mark exam answers.
                - Avoid duplicate or repetitive questions.
                - Return JSON with schema:
                  { "questions": [ { "questionText": "...", "answerText": "...", "marks": %d, "questionType": "%s" } ] }
                """, safeCount, subject, chapter != null ? chapter : "General", safeMarks, safeType, difficulty, rag.contextText(), safeMarks, safeMarks, safeType);

        GeneratedQuestionList result = examAiService.generateJson(prompt, GeneratedQuestionList.class);
        List<ImportantQuestion> savedList = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        LocalDateTime now = LocalDateTime.now();
        String sourceRef = String.join(", ", rag.sourceReferences());

        if (result != null && result.getQuestions() != null) {
            for (GeneratedQuestionItem item : result.getQuestions()) {
                if (item.getQuestionText() == null || item.getQuestionText().isBlank()) continue;
                String normalized = item.getQuestionText().trim().toLowerCase();
                if (!seen.add(normalized)) continue; // avoid duplicates in session

                ImportantQuestion q = ImportantQuestion.builder()
                        .user(user)
                        .documentId(documentId)
                        .subject(subject)
                        .chapter(chapter)
                        .marks(item.getMarks() != null ? item.getMarks() : safeMarks)
                        .questionType(item.getQuestionType() != null ? item.getQuestionType() : safeType)
                        .difficulty(difficulty)
                        .questionText(item.getQuestionText().trim())
                        .answerText(item.getAnswerText() != null ? item.getAnswerText().trim() : "")
                        .sourceReference(sourceRef)
                        .saved(true)
                        .createdAt(now)
                        .build();
                savedList.add(questionRepository.save(q));
            }
        }

        userActivityService.logActivity(
                user,
                "IMPORTANT_QUESTIONS_GENERATED",
                "Generated " + savedList.size() + " Important Questions (" + safeMarks + "M) - " + subject,
                subject,
                documentId,
                savedList.isEmpty() ? null : savedList.get(0).getId(),
                "COMPLETED",
                null,
                null,
                null
        );
        return savedList;
    }

    public Page<ImportantQuestion> getUserQuestions(User user, Pageable pageable) {
        return questionRepository.findByUserOrderByCreatedAtDesc(user, pageable);
    }

    @Transactional
    public ImportantQuestion toggleSave(Long id, User user, boolean saved) {
        ImportantQuestion q = questionRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Important question not found"));
        q.setSaved(saved);
        return questionRepository.save(q);
    }
}
