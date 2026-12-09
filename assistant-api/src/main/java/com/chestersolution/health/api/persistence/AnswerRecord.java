package com.chestersolution.health.api.persistence;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** One question + AI answer, plus what the human reviewer did with it. */
@Entity
@Table(name = "answers")
public class AnswerRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 2000)
    private String question;

    @Lob
    private String answer;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "answer_citations", joinColumns = @JoinColumn(name = "answer_id"))
    private List<StoredCitation> citations = new ArrayList<>();

    private String confidence;
    private boolean needsReview;

    @Column(length = 2000)
    private String reviewReason;

    @Enumerated(EnumType.STRING)
    private ReviewStatus status;

    /** Reviewer's corrected text when status is EDITED. */
    @Lob
    private String reviewedAnswer;

    private long responseTimeMs;
    private Instant createdAt;
    private Instant reviewedAt;

    protected AnswerRecord() {
    }

    public AnswerRecord(String question, String answer, List<StoredCitation> citations, String confidence,
                        boolean needsReview, String reviewReason, long responseTimeMs) {
        this.question = question;
        this.answer = answer;
        this.citations = new ArrayList<>(citations);
        this.confidence = confidence;
        this.needsReview = needsReview;
        this.reviewReason = reviewReason;
        this.responseTimeMs = responseTimeMs;
        this.status = needsReview ? ReviewStatus.PENDING : ReviewStatus.AUTO_APPROVED;
        this.createdAt = Instant.now();
    }

    public void review(ReviewStatus newStatus, String editedAnswer) {
        this.status = newStatus;
        this.reviewedAnswer = editedAnswer;
        this.reviewedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getQuestion() { return question; }
    public String getAnswer() { return answer; }
    public List<StoredCitation> getCitations() { return citations; }
    public String getConfidence() { return confidence; }
    public boolean isNeedsReview() { return needsReview; }
    public String getReviewReason() { return reviewReason; }
    public ReviewStatus getStatus() { return status; }
    public String getReviewedAnswer() { return reviewedAnswer; }
    public long getResponseTimeMs() { return responseTimeMs; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getReviewedAt() { return reviewedAt; }
}
