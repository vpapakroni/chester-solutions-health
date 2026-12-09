package com.chestersolution.health.api.model;

/**
 * Body of POST /api/answers/{id}/review.
 * action: APPROVE, EDIT or REJECT. editedAnswer is required only for EDIT.
 */
public record ReviewRequest(Action action, String editedAnswer) {

    public enum Action { APPROVE, EDIT, REJECT }
}
