package com.chestersolution.health.api.persistence;

public enum ReviewStatus {
    AUTO_APPROVED, // confident answer, no review needed
    PENDING,       // flagged, waiting for a human
    APPROVED,      // human accepted the AI answer as is
    EDITED,        // human corrected the answer
    REJECTED       // human rejected the answer
}
