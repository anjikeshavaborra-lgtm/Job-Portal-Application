package com.jobportal.service;

import com.jobportal.model.*;
import com.jobportal.repository.ApplicationRepository;
import com.jobportal.repository.ChatMessageRepository;
import com.jobportal.repository.ChatSessionRepository;
import com.jobportal.repository.JobRepository;
import com.jobportal.repository.UserRepository;
import com.jobportal.util.InputSanitizer;
import com.jobportal.util.QueryIntentClassifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Implementation of chatbot service with AI integration and job portal data enrichment.
 */
@Service
public class ChatbotServiceImpl implements ChatbotService {

    private static final Logger logger = LoggerFactory.getLogger(ChatbotServiceImpl.class);
    private static final int SESSION_TIMEOUT_MINUTES = 60;

    private final ChatSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;
    private final ApiGateway apiGateway;
    private final InputSanitizer inputSanitizer;
    private final QueryIntentClassifier intentClassifier;

    public ChatbotServiceImpl(ChatSessionRepository sessionRepository,
                              ChatMessageRepository messageRepository,
                              UserRepository userRepository,
                              ApplicationRepository applicationRepository,
                              JobRepository jobRepository,
                              ApiGateway apiGateway,
                              InputSanitizer inputSanitizer,
                              QueryIntentClassifier intentClassifier) {
        this.sessionRepository = sessionRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
        this.apiGateway = apiGateway;
        this.inputSanitizer = inputSanitizer;
        this.intentClassifier = intentClassifier;
    }

    @Override
    @Transactional
    public ChatSession createSession(Long userId) {
        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        ChatSession session = new ChatSession();
        session.setUser(user);
        session.setStartedAt(LocalDateTime.now());
        session.setActive(true);
        session.setMessageCount(0);

        session = sessionRepository.save(session);
        logger.info("Created chat session {} for user {}", session.getId(), userId);
        return session;
    }

    @Override
    @Transactional
    public ChatMessage processMessage(String sessionId, String userMessage) {
        // Validate and get session
        ChatSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Chat session not found"));

        if (!session.isActive()) {
            throw new IllegalStateException("Chat session is closed");
        }

        // Check session timeout
        if (isSessionExpired(session)) {
            closeSession(sessionId);
            throw new IllegalStateException("Chat session has expired due to inactivity");
        }

        // Sanitize user input
        String sanitizedMessage = inputSanitizer.sanitize(userMessage);

        // Save user message
        ChatMessage userMsg = new ChatMessage();
        userMsg.setSession(session);
        userMsg.setSender(MessageSender.USER);
        userMsg.setContent(sanitizedMessage);
        userMsg.setTimestamp(LocalDateTime.now());
        
        // Classify query intent
        String intent = intentClassifier.classify(sanitizedMessage);
        userMsg.setQueryIntent(intent);
        
        messageRepository.save(userMsg);

        // Enrich with portal data if needed
        String contextData = enrichWithPortalData(session.getUser().getId(), sanitizedMessage);

        // Build chat request with context
        ChatRequest chatRequest = new ChatRequest();
        chatRequest.setMessage(sanitizedMessage);
        chatRequest.setContext(contextData);
        chatRequest.setConversationHistory(getRecentMessages(session, 5));

        // Get AI response
        ChatResponse aiResponse = apiGateway.sendChatMessage(chatRequest);

        // Save bot response
        ChatMessage botMsg = new ChatMessage();
        botMsg.setSession(session);
        botMsg.setSender(MessageSender.BOT);
        botMsg.setContent(aiResponse.getReply());
        botMsg.setTimestamp(LocalDateTime.now());
        botMsg.setQueryIntent(intent);
        
        messageRepository.save(botMsg);

        // Update session
        session.setMessageCount(session.getMessageCount() + 2);
        sessionRepository.save(session);

        logger.info("Processed message in session {}", sessionId);
        return botMsg;
    }

    @Override
    public List<ChatMessage> getChatHistory(String sessionId) {
        ChatSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Chat session not found"));

        return messageRepository.findBySessionOrderByTimestampAsc(session);
    }

    @Override
    @Transactional
    public void closeSession(String sessionId) {
        ChatSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Chat session not found"));

        session.setActive(false);
        session.setClosedAt(LocalDateTime.now());
        sessionRepository.save(session);

        logger.info("Closed chat session {}", sessionId);
    }

    @Override
    public String enrichWithPortalData(Long userId, String query) {
        String intent = intentClassifier.classify(query);
        StringBuilder context = new StringBuilder();

        AppUser user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return "";
        }

        switch (intent) {
            case "APPLICATION_STATUS":
                // Get user's applications
                if (user.getRole() == Role.STUDENT) {
                    List<Application> applications = applicationRepository.findByStudent(user);
                    if (!applications.isEmpty()) {
                        context.append("User's recent applications:\n");
                        applications.stream().limit(5).forEach(app -> {
                            context.append(String.format("- %s at %s: %s\n",
                                    app.getJob().getTitle(),
                                    app.getJob().getEmployer().getFullName(),
                                    app.getStatus()));
                        });
                    }
                }
                break;

            case "JOB_RECOMMENDATIONS":
                // Get matching jobs
                if (user.getRole() == Role.STUDENT && user.getProfile() != null) {
                    List<Job> jobs = jobRepository.findByActiveTrue().stream()
                            .limit(5)
                            .collect(Collectors.toList());
                    
                    if (!jobs.isEmpty()) {
                        context.append("Recommended jobs based on profile:\n");
                        jobs.forEach(job -> {
                            context.append(String.format("- %s at %s (%s)\n",
                                    job.getTitle(),
                                    job.getEmployer().getFullName(),
                                    job.getExperienceLevel()));
                        });
                    }
                }
                break;

            case "PROFILE_COMPLETION":
                // Check profile completeness
                if (user.getRole() == Role.STUDENT && user.getProfile() != null) {
                    StudentProfile profile = user.getProfile();
                    context.append("Profile status:\n");
                    context.append("- Skills: ").append(profile.getSkills() != null ? "✓" : "Missing").append("\n");
                    context.append("- Resume: ").append(profile.getResumeFileName() != null ? "✓" : "Missing").append("\n");
                }
                break;

            case "EMPLOYER_APPLICANTS":
                // Get applicants for employer's jobs
                if (user.getRole() == Role.EMPLOYER) {
                    List<Job> employerJobs = jobRepository.findByEmployer(user);
                    if (!employerJobs.isEmpty()) {
                        context.append("Your job postings:\n");
                        employerJobs.stream().limit(5).forEach(job -> {
                            long applicantCount = applicationRepository.findByJob(job).size();
                            context.append(String.format("- %s: %d applicants\n",
                                    job.getTitle(), applicantCount));
                        });
                    }
                }
                break;

            default:
                // No specific context needed
                break;
        }

        return context.toString();
    }

    /**
     * Checks if session has expired due to inactivity.
     */
    private boolean isSessionExpired(ChatSession session) {
        List<ChatMessage> messages = messageRepository.findBySessionOrderByTimestampDesc(session);
        if (messages.isEmpty()) {
            return LocalDateTime.now().isAfter(session.getStartedAt().plusMinutes(SESSION_TIMEOUT_MINUTES));
        }
        
        LocalDateTime lastMessageTime = messages.get(0).getTimestamp();
        return LocalDateTime.now().isAfter(lastMessageTime.plusMinutes(SESSION_TIMEOUT_MINUTES));
    }

    /**
     * Gets recent messages for conversation context.
     */
    private String getRecentMessages(ChatSession session, int limit) {
        List<ChatMessage> recentMessages = messageRepository.findBySessionOrderByTimestampDesc(session)
                .stream()
                .limit(limit)
                .collect(Collectors.toList());

        StringBuilder history = new StringBuilder();
        for (int i = recentMessages.size() - 1; i >= 0; i--) {
            ChatMessage msg = recentMessages.get(i);
            history.append(msg.getSender()).append(": ").append(msg.getContent()).append("\n");
        }
        
        return history.toString();
    }

    /**
     * Scheduled task to close inactive chat sessions after 60 minutes.
     * Runs every 10 minutes.
     */
    @Scheduled(fixedRate = 600000) // 10 minutes in milliseconds
    @Transactional
    public void cleanupInactiveSessions() {
        LocalDateTime cutoffTime = LocalDateTime.now().minusMinutes(SESSION_TIMEOUT_MINUTES);
        
        // Find all active sessions
        List<ChatSession> activeSessions = sessionRepository.findByActive(true);
        
        int closedCount = 0;
        for (ChatSession session : activeSessions) {
            // Get last message time
            List<ChatMessage> messages = messageRepository.findBySessionOrderByTimestampDesc(session);
            LocalDateTime lastActivityTime = messages.isEmpty() 
                    ? session.getStartedAt() 
                    : messages.get(0).getTimestamp();
            
            // Close if inactive for more than SESSION_TIMEOUT_MINUTES
            if (lastActivityTime.isBefore(cutoffTime)) {
                session.setActive(false);
                session.setClosedAt(LocalDateTime.now());
                sessionRepository.save(session);
                closedCount++;
                logger.info("Auto-closed inactive session {} (last activity: {})", 
                        session.getId(), lastActivityTime);
            }
        }
        
        if (closedCount > 0) {
            logger.info("Cleanup task closed {} inactive sessions", closedCount);
        }
    }
}
