package com.chestersolution.health.api.controller;

import com.chestersolution.health.api.model.ReviewRequest;
import com.chestersolution.health.api.persistence.AnswerRecord;
import com.chestersolution.health.api.persistence.AnswerRecordRepository;
import com.chestersolution.health.api.persistence.ReviewStatus;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/answers")
public class ReviewController {

    private final AnswerRecordRepository repository;

    public ReviewController(AnswerRecordRepository repository) {
        this.repository = repository;
    }

    /** Latest 20 answers, newest first (for the "recent answers" list in the UI). */
    @GetMapping("/recent")
    public List<AnswerRecord> recent() {
        return repository.findTop20ByOrderByCreatedAtDesc();
    }

    /** Answers waiting for a human. */
    @GetMapping("/pending")
    public List<AnswerRecord> pending() {
        return repository.findByStatusOrderByCreatedAtDesc(ReviewStatus.PENDING);
    }

    @PostMapping("/{id}/review")
    @Transactional
    public AnswerRecord review(@PathVariable Long id, @RequestBody ReviewRequest request) {
        AnswerRecord record = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Answer " + id + " not found"));

        if (request.action() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "action is required");
        }
        switch (request.action()) {
            case APPROVE -> record.review(ReviewStatus.APPROVED, null);
            case REJECT -> record.review(ReviewStatus.REJECTED, null);
            case EDIT -> {
                if (request.editedAnswer() == null || request.editedAnswer().isBlank()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "editedAnswer is required for EDIT");
                }
                record.review(ReviewStatus.EDITED, request.editedAnswer());
            }
        }
        return repository.save(record);
    }
}
