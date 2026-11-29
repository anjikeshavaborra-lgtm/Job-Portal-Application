package com.jobportal.controller;

import com.jobportal.model.ChatMessage;
import com.jobportal.model.ChatSession;
import com.jobportal.service.ChatbotService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST controller for chatbot endpoints.
 */
@RestController
@RequestMapping("/api/chatbot")
public class ChatbotController {

    private final ChatbotService chatbotService;

    public ChatbotController(ChatbotService chatbotService) {
        this.chatbotService = chatbotService;
    }

    /**
     * Creates a new chat session.
     * POST /api/chatbot/session
     */
    @PostMapping("/session")
    public ResponseEntity<Map<String, Object>> createSession(Authentication authentication) {
        try {
            if (authentication == null || !authentication.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Authentication required"));
            }

            Long userId = getUserIdFromAuthentication(authentication);
            ChatSession session = chatbotService.createSession(userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("sessionId", session.getId());
            response.put("startedAt", session.getStartedAt());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to create chat session"));
        }
    }

    /**
     * Sends a message in a chat session.
     * POST /api/chatbot/message
     */
    @PostMapping("/message")
    public ResponseEntity<Map<String, Object>> sendMessage(
            @Valid @RequestBody ChatMessageRequest request,
            Authentication authentication) {
        
        try {
            if (authentication == null || !authentication.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Authentication required"));
            }

            ChatMessage response = chatbotService.processMessage(
                    request.getSessionId(),
                    request.getMessage()
            );

            Map<String, Object> responseMap = new HashMap<>();
            responseMap.put("success", true);
            responseMap.put("message", response.getContent());
            responseMap.put("timestamp", response.getTimestamp());
            responseMap.put("sender", response.getSender());

            return ResponseEntity.ok(responseMap);
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to process message"));
        }
    }

    /**
     * Retrieves chat history for a session.
     * GET /api/chatbot/history/{sessionId}
     */
    @GetMapping("/history/{sessionId}")
    public ResponseEntity<Map<String, Object>> getChatHistory(
            @PathVariable String sessionId,
            Authentication authentication) {
        
        try {
            if (authentication == null || !authentication.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Authentication required"));
            }

            List<ChatMessage> history = chatbotService.getChatHistory(sessionId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("sessionId", sessionId);
            response.put("messages", history);
            response.put("messageCount", history.size());

            return ResponseEntity.ok(response);
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve chat history"));
        }
    }

    /**
     * Closes a chat session.
     * POST /api/chatbot/session/{sessionId}/close
     */
    @PostMapping("/session/{sessionId}/close")
    public ResponseEntity<Map<String, Object>> closeSession(
            @PathVariable String sessionId,
            Authentication authentication) {
        
        try {
            if (authentication == null || !authentication.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Authentication required"));
            }

            chatbotService.closeSession(sessionId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Chat session closed successfully");

            return ResponseEntity.ok(response);
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to close chat session"));
        }
    }

    /**
     * Extracts user ID from authentication.
     */
    private Long getUserIdFromAuthentication(Authentication authentication) {
        // This is a simplified implementation
        // In production, you would extract the actual user ID from the authentication principal
        return 1L; // Placeholder
    }

    /**
     * Request DTO for sending chat messages.
     */
    public static class ChatMessageRequest {
        @NotBlank(message = "Session ID is required")
        private String sessionId;

        @NotBlank(message = "Message is required")
        private String message;

        public String getSessionId() {
            return sessionId;
        }

        public void setSessionId(String sessionId) {
            this.sessionId = sessionId;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }
}
