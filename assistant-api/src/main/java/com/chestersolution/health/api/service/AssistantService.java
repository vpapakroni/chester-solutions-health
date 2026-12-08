package com.chestersolution.health.api.service;

import com.chestersolution.health.api.model.AssistantAnswer;
import com.chestersolution.health.api.model.AssistantAnswer.Confidence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AssistantService {

    private static final Logger log = LoggerFactory.getLogger(AssistantService.class);

    private final ChatClient chatClient;

    public AssistantService(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    public AssistantAnswer ask(String question) {
        if (question == null || question.isBlank()) {
            return failure("Please enter a question.", "Empty question");
        }
        try {
            // Claude decides which tools to call; Spring AI runs them through MCP
            // and converts the final JSON reply into an AssistantAnswer.
            AssistantAnswer answer = chatClient.prompt()
                    .user(question)
                    .call()
                    .entity(AssistantAnswer.class);

            return enforceReviewRules(answer);
        } catch (Exception e) {
            log.error("Failed to answer question: {}", question, e);
            return failure("Sorry, I couldn't get an answer right now.", "Error: " + e.getMessage());
        }
    }

    /** Don't trust the model's own needsReview flag alone; apply our own rules too. */
    private AssistantAnswer enforceReviewRules(AssistantAnswer a) {
        if (a == null) {
            return failure("No answer was produced.", "Empty model response");
        }
        boolean noCitations = a.citations() == null || a.citations().isEmpty();
        boolean notHigh = a.confidence() != Confidence.HIGH;

        if (a.needsReview() || noCitations || notHigh) {
            String reason = a.reviewReason() != null ? a.reviewReason()
                    : noCitations ? "Answer has no label citations"
                    : "Confidence is " + a.confidence();
            return new AssistantAnswer(a.answer(), a.citations(), a.confidence(), true, reason);
        }
        return a;
    }

    private AssistantAnswer failure(String message, String reason) {
        return new AssistantAnswer(message, List.of(), Confidence.LOW, true, reason);
    }
}
