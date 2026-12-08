package com.chestersolution.health.api.model;

import java.util.List;

/**
 * Structured answer returned to the frontend. Claude fills this in (Spring AI maps its JSON
 * output into the record), and AssistantService then double-checks needsReview.
 */
public record AssistantAnswer(
        String answer,
        List<Citation> citations,
        Confidence confidence,
        boolean needsReview,
        String reviewReason) {

    public enum Confidence { HIGH, MEDIUM, LOW }

    /** One piece of label text the answer relies on. */
    public record Citation(String drugName, String section, String quote) {
    }
}
