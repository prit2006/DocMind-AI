package com.substring.docmind.controller;

import com.substring.docmind.entity.ChatMessage;
import com.substring.docmind.entity.Conversation;
import com.substring.docmind.entity.DocumentMetadata;
import com.substring.docmind.entity.Role;
import com.substring.docmind.entity.User;
import com.substring.docmind.exception.ResourceNotFoundException;
import com.substring.docmind.repository.ChatMessageRepository;
import com.substring.docmind.repository.ConversationRepository;
import com.substring.docmind.repository.DocumentMetadataRepo;
import com.substring.docmind.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserRepository userRepository;
    private final ConversationRepository conversationRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final DocumentMetadataRepo documentMetadataRepo;
    private final ChatClient.Builder chatClientBuilder;

    @PostMapping("/chat")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, String>> adminChat(@RequestBody Map<String, String> body) {
        String question = body.getOrDefault("question", "").trim();
        if (question.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("answer", "Please provide a system-related question."));
        }

        List<User> allUsers = userRepository.findAll();
        List<Conversation> allConversations = conversationRepository.findAll();
        List<DocumentMetadata> allDocuments = documentMetadataRepo.findAllByOrderByCreatedAtDesc();

        StringBuilder ctx = new StringBuilder();
        ctx.append("=== DOCMIND AI SYSTEM DATABASE SNAPSHOT ===\n");
        ctx.append("Total Users: ").append(allUsers.size()).append("\n");
        ctx.append("Total Conversations: ").append(allConversations.size()).append("\n");
        ctx.append("Total Documents: ").append(allDocuments.size()).append("\n\n");

        ctx.append("--- USERS ---\n");
        for (User u : allUsers) {
            long convCount = allConversations.stream()
                    .filter(c -> c.getUser() != null && c.getUser().getId().equals(u.getId()))
                    .count();
            long docCount = allDocuments.stream()
                    .filter(d -> d.getUser() != null && d.getUser().getId().equals(u.getId()))
                    .count();
            ctx.append("- ID: ").append(u.getId())
               .append(" | Username: ").append(u.getUsername())
               .append(" | Email: ").append(u.getEmail())
               .append(" | Role: ").append(u.getRole())
               .append(" | Conversations: ").append(convCount)
               .append(" | Documents: ").append(docCount).append("\n");
        }

        ctx.append("\n--- CONVERSATIONS ---\n");
        for (Conversation c : allConversations) {
            String owner = c.getUser() != null ? c.getUser().getUsername() : "Unknown";
            int msgCount = chatMessageRepository.findByConversation_IdOrderByCreatedAtAsc(c.getId()).size();
            ctx.append("- ID: ").append(c.getId())
               .append(" | Title: ").append(c.getTitle())
               .append(" | User: ").append(owner)
               .append(" | Messages: ").append(msgCount)
               .append(" | Updated: ").append(c.getUpdatedAt()).append("\n");
        }

        ctx.append("\n--- DOCUMENTS ---\n");
        for (DocumentMetadata d : allDocuments) {
            String owner = d.getUser() != null ? d.getUser().getUsername() : "Unknown";
            ctx.append("- File: ").append(d.getFilename())
               .append(" | Owner: ").append(owner)
               .append(" | Status: ").append(d.getStatus())
               .append(" | Created: ").append(d.getCreatedAt()).append("\n");
        }

        String systemPrompt = """
                You are the DocMind AI System Administrator Assistant.
                STRICT RULES:
                1. You MUST ONLY answer questions related to the DocMind AI system, its users, their conversations/chats, uploaded documents, and system statistics using the live database snapshot provided below.
                2. If the user asks about ANY other topic (general knowledge, coding help, math, weather, personal questions, or anything unrelated to DocMind AI system administration), you MUST politely refuse and state: "I am the DocMind AI System Assistant and can only answer questions about DocMind AI users, chats, documents, and system status."
                3. Format your responses clearly using Markdown (tables, bullet points, bold text).

                """ + ctx;

        try {
            String answer = chatClientBuilder.build()
                    .prompt()
                    .system(systemPrompt)
                    .user(question)
                    .call()
                    .content();

            return ResponseEntity.ok(Map.of("answer", answer != null ? answer : "No response generated."));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("answer", "System AI Error: " + e.getMessage()));
        }
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Long>> getStats() {
        long nonAdminUsers = userRepository.findAll().stream()
                .filter(u -> u.getRole() != Role.ADMIN)
                .count();
        return ResponseEntity.ok(Map.of(
                "totalUsers", nonAdminUsers,
                "totalConversations", conversationRepository.count(),
                "totalDocuments", documentMetadataRepo.count()
        ));
    }

    @GetMapping("/users")
    public ResponseEntity<List<Map<String, Object>>> getAllUsers() {
        List<Map<String, Object>> users = userRepository.findAll().stream()
                .map(u -> Map.<String, Object>of(
                        "id", u.getId(),
                        "username", u.getUsername(),
                        "email", u.getEmail() != null ? u.getEmail() : "",
                        "role", u.getRole().name()
                ))
                .toList();
        return ResponseEntity.ok(users);
    }

    @DeleteMapping("/users/{userId}")
    @Transactional
    public ResponseEntity<Map<String, String>> deleteUser(@PathVariable Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole() == Role.ADMIN && "Admin@2006".equals(user.getUsername())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Cannot delete primary admin user"));
        }

        List<Conversation> conversations = conversationRepository.findByUserOrderByUpdatedAtDesc(user);
        for (Conversation conv : conversations) {
            chatMessageRepository.deleteByConversation_Id(conv.getId());
        }
        conversationRepository.deleteAll(conversations);

        List<DocumentMetadata> docs = documentMetadataRepo.findByUserOrderByCreatedAtDesc(user);
        documentMetadataRepo.deleteAll(docs);

        userRepository.delete(user);
        return ResponseEntity.ok(Map.of("message", "User deleted successfully"));
    }

    @GetMapping("/users/{userId}/conversations")
    public ResponseEntity<List<Map<String, Object>>> getUserConversations(@PathVariable Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return ResponseEntity.ok(mapConversations(conversationRepository.findByUserOrderByUpdatedAtDesc(user)));
    }

    @GetMapping("/conversations")
    public ResponseEntity<List<Map<String, Object>>> getAllConversations() {
        return ResponseEntity.ok(mapConversations(conversationRepository.findAll()));
    }

    @GetMapping("/conversations/{conversationId}/messages")
    public ResponseEntity<List<Map<String, Object>>> getConversationMessages(@PathVariable String conversationId) {
        List<ChatMessage> messages = chatMessageRepository.findByConversation_IdOrderByCreatedAtAsc(conversationId);
        List<Map<String, Object>> result = messages.stream()
                .map(m -> Map.<String, Object>of(
                        "id", m.getId(),
                        "content", m.getContent(),
                        "messageType", m.getMessageType().name(),
                        "createdAt", m.getCreatedAt().toString()
                ))
                .toList();
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/conversations/{conversationId}")
    @Transactional
    public ResponseEntity<Map<String, String>> deleteConversation(@PathVariable String conversationId) {
        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
        chatMessageRepository.deleteByConversation_Id(conversationId);
        conversationRepository.delete(conv);
        return ResponseEntity.ok(Map.of("message", "Conversation deleted successfully"));
    }

    @GetMapping("/documents")
    public ResponseEntity<List<Map<String, Object>>> getAllDocuments() {
        List<Map<String, Object>> docs = documentMetadataRepo.findAllByOrderByCreatedAtDesc().stream()
                .map(d -> Map.<String, Object>of(
                        "id", d.getId().toString(),
                        "fileName", d.getFilename() != null ? d.getFilename() : "Untitled",
                        "status", d.getStatus().name(),
                        "username", d.getUser() != null ? d.getUser().getUsername() : "Unknown",
                        "createdAt", d.getCreatedAt() != null ? d.getCreatedAt().toString() : ""
                ))
                .toList();
        return ResponseEntity.ok(docs);
    }

    @DeleteMapping("/documents/{documentId}")
    public ResponseEntity<Map<String, String>> deleteDocument(@PathVariable UUID documentId) {
        DocumentMetadata doc = documentMetadataRepo.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        documentMetadataRepo.delete(doc);
        return ResponseEntity.ok(Map.of("message", "Document deleted successfully"));
    }

    private List<Map<String, Object>> mapConversations(List<Conversation> conversations) {
        return conversations.stream()
                .map(c -> Map.<String, Object>of(
                        "id", c.getId(),
                        "title", c.getTitle() != null ? c.getTitle() : "Untitled",
                        "username", c.getUser() != null ? c.getUser().getUsername() : "Unknown",
                        "userId", c.getUser() != null ? c.getUser().getId() : 0L,
                        "createdAt", c.getCreatedAt() != null ? c.getCreatedAt().toString() : "",
                        "updatedAt", c.getUpdatedAt() != null ? c.getUpdatedAt().toString() : ""
                ))
                .toList();
    }
}
