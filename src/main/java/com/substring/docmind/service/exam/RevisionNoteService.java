package com.substring.docmind.service.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.RevisionNote;
import com.substring.docmind.exception.ResourceNotFoundException;
import com.substring.docmind.repository.exam.RevisionNoteRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class RevisionNoteService {

    private final RevisionNoteRepository noteRepository;
    private final ExamAiService examAiService;
    private final UserActivityService userActivityService;

    @Data
    public static class GeneratedNote {
        private String title;
        private String content;
        private String keyTakeaways;
        private String formulas;
        private String checklist;
    }

    @Transactional
    public RevisionNote generateNote(
            User user, String documentId, String subject, String chapter, String topic, String noteType) {

        String safeType = "LAST_MINUTE".equalsIgnoreCase(noteType) ? "LAST_MINUTE" : "QUICK_REVISION";
        String query = subject + " " + (chapter != null ? chapter : "") + " " + (topic != null ? topic : "");
        ExamAiService.RagContext rag = examAiService.retrieveUserContext(query, documentId, user, 6);

        String prompt = String.format("""
                Generate %s notes from the document context below.
                Subject: %s
                Chapter: %s
                Topic: %s

                Document Context:
                %s

                Requirements:
                - Highlight important definitions, concepts, and bullet points.
                - Include key takeaways.
                - %s
                - Return JSON with schema:
                  {
                    "title": "...",
                    "content": "Markdown formatted revision notes",
                    "keyTakeaways": "Bullet-pointed key takeaways in Markdown",
                    "formulas": "Important formulas or rules (or 'N/A' if none)",
                    "checklist": "Quick revision checklist items in Markdown"
                  }
                """,
                safeType.equals("LAST_MINUTE") ? "compact last-minute exam revision" : "chapter-wise quick revision",
                subject,
                chapter != null ? chapter : "All Chapters",
                topic != null ? topic : "Key Topics",
                rag.contextText(),
                safeType.equals("LAST_MINUTE")
                        ? "Keep it ultra-compact with high-priority definitions, formulas, and a last-minute checklist."
                        : "Make it easy to understand and structured for quick revision."
        );

        GeneratedNote generated = examAiService.generateJson(prompt, GeneratedNote.class);
        LocalDateTime now = LocalDateTime.now();

        RevisionNote note = RevisionNote.builder()
                .user(user)
                .documentId(documentId)
                .subject(subject)
                .chapter(chapter)
                .topic(topic)
                .noteType(safeType)
                .title(generated.getTitle() != null ? generated.getTitle() : subject + " Revision Notes")
                .content(generated.getContent() != null ? generated.getContent() : "")
                .keyTakeaways(generated.getKeyTakeaways())
                .formulas(generated.getFormulas())
                .checklist(generated.getChecklist())
                .saved(true)
                .createdAt(now)
                .updatedAt(now)
                .build();

        RevisionNote saved = noteRepository.save(note);
        userActivityService.logActivity(
                user,
                "REVISION_NOTES_GENERATED",
                (safeType.equals("LAST_MINUTE") ? "Last-Minute Revision: " : "Quick Revision: ") + saved.getTitle(),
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

    public Page<RevisionNote> getUserNotes(User user, Pageable pageable) {
        return noteRepository.findByUserOrderByCreatedAtDesc(user, pageable);
    }

    public RevisionNote getNote(Long id, User user) {
        return noteRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Revision note not found"));
    }
}
