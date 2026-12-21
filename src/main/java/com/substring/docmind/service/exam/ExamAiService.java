package com.substring.docmind.service.exam;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.substring.docmind.entity.DocumentMetadata;
import com.substring.docmind.entity.User;
import com.substring.docmind.repository.DocumentMetadataRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ExamAiService {

    private final ChatClient examChatClient;
    private final VectorStore vectorStore;
    private final DocumentMetadataRepo documentMetadataRepo;
    private final ObjectMapper objectMapper;

    public ExamAiService(
            ChatClient.Builder chatClientBuilder,
            VectorStore vectorStore,
            DocumentMetadataRepo documentMetadataRepo,
            ObjectMapper objectMapper) {
        this.examChatClient = chatClientBuilder
                .defaultSystem("You are an expert academic tutor and exam preparation assistant. " +
                        "Always ground your answers in the provided document context when available. " +
                        "Be clear, accurate, and student-friendly.")
                .build();
        this.vectorStore = vectorStore;
        this.documentMetadataRepo = documentMetadataRepo;
        this.objectMapper = objectMapper;
    }

    public record RagContext(String contextText, List<String> sourceReferences, String documentName) {}

    public RagContext retrieveUserContext(String query, String documentId, User user, int topK) {
        String docName = null;
        if (documentId != null && !documentId.isBlank()) {
            try {
                DocumentMetadata doc = documentMetadataRepo.findById(java.util.UUID.fromString(documentId))
                        .filter(d -> d.getUser().getId().equals(user.getId()))
                        .orElse(null);
                if (doc != null) {
                    docName = doc.getFilename();
                }
            } catch (IllegalArgumentException ignored) {
                log.warn("Invalid documentId UUID format: {}", documentId);
            }
        }

        FilterExpressionBuilder b = new FilterExpressionBuilder();
        Filter.Expression filter = (documentId != null && !documentId.isBlank())
                ? b.and(b.eq("userId", user.getId().toString()), b.eq("documentId", documentId)).build()
                : b.eq("userId", user.getId().toString()).build();

        List<Document> docs = Collections.emptyList();
        try {
            SearchRequest request = SearchRequest.builder()
                    .query(query != null && !query.isBlank() ? query : "exam preparation summary")
                    .topK(topK)
                    .similarityThreshold(0.0)
                    .filterExpression(filter)
                    .build();
            docs = vectorStore.similaritySearch(request);
        } catch (Exception e) {
            log.warn("Vector search failed for user {}: {}", user.getUsername(), e.getMessage());
        }

        if (docs == null || docs.isEmpty()) {
            return new RagContext("No specific document chunks found. Use general academic knowledge for the requested subject/topic.", Collections.emptyList(), docName);
        }

        String contextText = docs.stream()
                .map(d -> {
                    Object fileName = d.getMetadata().getOrDefault("fileName", "Document");
                    Object page = d.getMetadata().getOrDefault("page_number", "");
                    return "[Source: " + fileName + (page.toString().isEmpty() ? "" : " p." + page) + "]\n" + d.getText();
                })
                .collect(Collectors.joining("\n\n---\n\n"));

        List<String> refs = docs.stream()
                .map(d -> {
                    Object fileName = d.getMetadata().getOrDefault("fileName", "Document");
                    Object page = d.getMetadata().getOrDefault("page_number", "");
                    return fileName + (page.toString().isEmpty() ? "" : " (Page " + page + ")");
                })
                .distinct()
                .toList();

        return new RagContext(contextText, refs, docName);
    }

    public String generateText(String userPrompt) {
        try {
            String response = examChatClient.prompt()
                    .user(userPrompt)
                    .call()
                    .content();
            return response != null ? response : "";
        } catch (Exception e) {
            log.error("Gemini AI call failed: {}", e.getMessage(), e);
            throw new IllegalStateException("AI service is temporarily unavailable. Please try again.", e);
        }
    }

    public <T> T generateJson(String userPrompt, Class<T> targetType) {
        String raw = generateText(userPrompt + "\n\nIMPORTANT: Return ONLY valid JSON matching the requested schema. Do not include markdown fences or extra commentary.");
        String cleaned = stripMarkdownFences(raw);
        try {
            return objectMapper.readValue(cleaned, targetType);
        } catch (Exception e) {
            log.error("Failed to parse AI JSON response: {}", cleaned, e);
            throw new IllegalStateException("AI returned an invalid structured response. Please try again.", e);
        }
    }

    private String stripMarkdownFences(String raw) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("```json")) {
            trimmed = trimmed.substring(7);
        } else if (trimmed.startsWith("```")) {
            trimmed = trimmed.substring(3);
        }
        if (trimmed.endsWith("```")) {
            trimmed = trimmed.substring(0, trimmed.length() - 3);
        }
        return trimmed.trim();
    }
}
