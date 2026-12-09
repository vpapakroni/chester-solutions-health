package com.chestersolution.health.api.model;

import com.chestersolution.health.api.persistence.ReviewStatus;

/**
 * What /api/ask returns: the AI answer plus fields our Java code fills in
 * (id for reviewing, status, timing). Claude never fills these.
 */
public record AskResponse(
        Long id,
        AssistantAnswer answer,
        ReviewStatus status,
        long responseTimeMs) {
}
