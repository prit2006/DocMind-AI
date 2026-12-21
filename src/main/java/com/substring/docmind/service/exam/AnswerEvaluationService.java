package com.substring.docmind.service.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.AnswerEvaluation;
import com.substring.docmind.repository.exam.AnswerEvaluationRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AnswerEvaluationService {

    private final AnswerEvaluationRepository evaluationRepository;
    private final ExamAiService examAiService;
    private final UserActivityService userActivityService;

    @Data
    public static class AiEvaluationResult {
        private Double estimatedMarks;
        private String referenceAnswer;
        private String feedback;
        private String strengths;
        private String improvements;
    }

    @Transactional
    public AnswerEvaluation evaluateAnswer(
            User user, String documentId, String subject, String questionText, String studentAnswer, int maxMarks) {

        int safeMaxMarks = Math.min(Math.max(maxMarks, 1), 100);
        ExamAiService.RagContext rag = examAiService.retrieveUserContext(questionText, documentId, user, 5);

        String prompt = String.format("""
                Evaluate the student's written answer against the document context.
                Subject: %s
                Question: %s
                Maximum Marks: %d
                Student's Answer: %s

                Document Context:
                %s

                Requirements:
                - Evaluate correctness, relevance, completeness, and key concepts.
                - Provide AI-based estimated marks between 0 and %d.
                - Return JSON with schema:
                  {
                    "estimatedMarks": 0.0,
                    "referenceAnswer": "Ideal reference answer based on the document",
                    "feedback": "Constructive overall feedback (note: AI-based estimated marks)",
                    "strengths": "What the student did well",
                    "improvements": "Specific suggestions to improve"
                  }
                """, subject, questionText, safeMaxMarks, studentAnswer, rag.contextText(), safeMaxMarks);

        AiEvaluationResult result = examAiService.generateJson(prompt, AiEvaluationResult.class);
        double marks = result.getEstimatedMarks() != null
                ? Math.min(Math.max(result.getEstimatedMarks(), 0.0), safeMaxMarks)
                : 0.0;

        AnswerEvaluation evaluation = AnswerEvaluation.builder()
                .user(user)
                .documentId(documentId)
                .subject(subject)
                .questionText(questionText)
                .studentAnswer(studentAnswer)
                .referenceAnswer(result.getReferenceAnswer())
                .maxMarks(safeMaxMarks)
                .estimatedMarks(Math.round(marks * 100.0) / 100.0)
                .feedback(result.getFeedback() != null ? result.getFeedback() : "Evaluated by AI.")
                .strengths(result.getStrengths())
                .improvements(result.getImprovements())
                .createdAt(LocalDateTime.now())
                .build();

        AnswerEvaluation saved = evaluationRepository.save(evaluation);
        double pct = Math.round((saved.getEstimatedMarks() * 100.0 / safeMaxMarks) * 100.0) / 100.0;

        userActivityService.logActivity(
                user,
                "ANSWER_EVALUATED",
                "Answer Evaluated: " + subject,
                subject,
                documentId,
                saved.getId(),
                "COMPLETED",
                pct,
                null,
                null
        );
        return saved;
    }

    public Page<AnswerEvaluation> getUserEvaluations(User user, Pageable pageable) {
        return evaluationRepository.findByUserOrderByCreatedAtDesc(user, pageable);
    }
}
