package com.chestersolution.health.api.service;

import com.chestersolution.health.api.model.AskResponse;
import com.chestersolution.health.api.model.AssistantAnswer;
import com.chestersolution.health.api.model.AssistantAnswer.Citation;
import com.chestersolution.health.api.model.AssistantAnswer.Confidence;
import com.chestersolution.health.api.persistence.AnswerRecord;
import com.chestersolution.health.api.persistence.AnswerRecordRepository;
import com.chestersolution.health.api.persistence.StoredCitation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AssistantService {

    private static final Logger log = LoggerFactory.getLogger(AssistantService.class);

    private final ChatClient chatClient;
    private final CitationVerifier citationVerifier;
    private final AnswerRecordRepository repository;

    public AssistantService(ChatClient chatClient, CitationVerifier citationVerifier,
                            AnswerRecordRepository repository) {
        this.chatClient = chatClient;
        this.citationVerifier = citationVerifier;
        this.repository = repository;
    }

    public AskResponse ask(String question) {
        long start = System.currentTimeMillis();

        AssistantAnswer answer = callModel(question);
        List<Boolean> verified = citationVerifier.verify(answer.citations());
        answer = enforceReviewRules(answer, verified);

        long elapsed = System.currentTimeMillis() - start;
        AnswerRecord saved = repository.save(toRecord(question, answer, verified, elapsed));

        return new AskResponse(saved.getId(), answer, saved.getStatus(), elapsed);
    }

    private AssistantAnswer callModel(String question) {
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
            return answer != null ? answer : failure("No answer was produced.", "Empty model response");
        } catch (Exception e) {
            log.error("Failed to answer question: {}", question, e);
            return failure("Sorry, I couldn't get an answer right now.", "Error: " + e.getMessage());
        }
    }

    /** Don't trust the model's own needsReview flag alone; apply code-based rules too. */
    private AssistantAnswer enforceReviewRules(AssistantAnswer a, List<Boolean> verified) {
        List<String> reasons = new ArrayList<>();
        if (a.needsReview() && a.reviewReason() != null && !a.reviewReason().isBlank()) {
            reasons.add(a.reviewReason());
        }
        if (a.citations() == null || a.citations().isEmpty()) {
            reasons.add("Answer has no label citations");
        }
        if (a.confidence() != Confidence.HIGH && reasons.isEmpty()) {
            reasons.add("Confidence is " + a.confidence());
        }
        long unverified = verified.stream().filter(v -> !v).count();
        if (unverified > 0) {
            reasons.add(unverified + " citation(s) not found word for word in the cited label section");
        }

        if (a.needsReview() && reasons.isEmpty()) {
            reasons.add("Flagged by model");
        }
        boolean needsReview = a.needsReview() || !reasons.isEmpty();
        return new AssistantAnswer(a.answer(), a.citations(), a.confidence(), needsReview,
                needsReview ? String.join("; ", reasons) : "");
    }

    private AnswerRecord toRecord(String question, AssistantAnswer a, List<Boolean> verified, long elapsedMs) {
        List<StoredCitation> citations = new ArrayList<>();
        List<Citation> source = a.citations() == null ? List.of() : a.citations();
        for (int i = 0; i < source.size(); i++) {
            Citation c = source.get(i);
            boolean ok = i < verified.size() && verified.get(i);
            citations.add(new StoredCitation(c.drugName(), c.section(), c.quote(), ok));
        }
        return new AnswerRecord(question, a.answer(), citations,
                a.confidence() == null ? null : a.confidence().name(),
                a.needsReview(), a.reviewReason(), elapsedMs);
    }

    private AssistantAnswer failure(String message, String reason) {
        return new AssistantAnswer(message, List.of(), Confidence.LOW, true, reason);
    }
}
