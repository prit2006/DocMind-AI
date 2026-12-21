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

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Long>> getStats() {
        return ResponseEntity.ok(Map.of(
                "totalUsers", userRepository.count(),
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
