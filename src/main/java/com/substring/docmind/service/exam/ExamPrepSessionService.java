package com.substring.docmind.service.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.ExamPreparationSession;
import com.substring.docmind.exception.ResourceNotFoundException;
import com.substring.docmind.repository.exam.ExamPreparationSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ExamPrepSessionService {

    private final ExamPreparationSessionRepository sessionRepository;
    private final ExamAiService examAiService;
    private final UserActivityService userActivityService;

    @Transactional
    public ExamPreparationSession generateSession(
            User user, String documentId, String subject, String chapter, String difficulty) {
        String query = subject + (chapter != null ? " " + chapter : "");
        ExamAiService.RagContext rag = examAiService.retrieveUserContext(query, documentId, user, 6);

        String prompt = String.format("""
                Create a comprehensive exam preparation guide for:
                Subject: %s
                Chapter/Topic: %s
                Difficulty: %s

                Document Context:
                %s

                Include:
                1. Core Concepts & Definitions
                2. Detailed Explanation in simple English
                3. Important Exam Points & Common Pitfalls
                4. Quick Summary
                Format cleanly in Markdown.
                """, subject, chapter != null ? chapter : "Full Subject", difficulty, rag.contextText());

        String content = examAiService.generateText(prompt);
        LocalDateTime now = LocalDateTime.now();

        ExamPreparationSession session = ExamPreparationSession.builder()
                .user(user)
                .documentId(documentId)
                .documentName(rag.documentName())
                .subject(subject)
                .chapter(chapter)
                .difficulty(difficulty)
                .generatedContent(content)
                .sourceReferences(String.join(", ", rag.sourceReferences()))
                .createdAt(now)
                .updatedAt(now)
                .build();

        ExamPreparationSession saved = sessionRepository.save(session);
        userActivityService.logActivity(
                user,
                "EXAM_PREP_GENERATED",
                "Exam Prep: " + subject + (chapter != null ? " - " + chapter : ""),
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

    public Page<ExamPreparationSession> getUserSessions(User user, Pageable pageable) {
        return sessionRepository.findByUserOrderByCreatedAtDesc(user, pageable);
    }

    public ExamPreparationSession getSession(Long id, User user) {
        return sessionRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Exam preparation session not found"));
    }
}
