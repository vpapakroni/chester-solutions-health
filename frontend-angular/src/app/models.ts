// Types matching the Spring Boot assistant-api (records in com.chestersolution.health.api).

export type Confidence = 'HIGH' | 'MEDIUM' | 'LOW';

export type ReviewStatus = 'AUTO_APPROVED' | 'PENDING' | 'APPROVED' | 'EDITED' | 'REJECTED';

export type ReviewAction = 'APPROVE' | 'EDIT' | 'REJECT';

export interface Citation {
  drugName: string;
  section: string;
  quote: string;
  /** Only present on saved records (StoredCitation); /api/ask does not return it. */
  verified?: boolean;
}

export interface AssistantAnswer {
  text: string;
  citations: Citation[];
  confidence: Confidence;
  needsReview: boolean;
  reviewReason: string | null;
}

/** POST /api/ask response. */
export interface AskResponse {
  id: number;
  answer: AssistantAnswer;
  status: ReviewStatus;
  responseTimeMs: number;
}

/** AnswerRecord entity, returned by /api/answers/recent and /api/answers/{id}/review. */
export interface AnswerRecord {
  id: number;
  question: string;
  answer: string;
  citations: Citation[];
  confidence: Confidence;
  needsReview: boolean;
  reviewReason: string | null;
  status: ReviewStatus;
  reviewedAnswer: string | null;
  responseTimeMs: number;
  createdAt: string;
  reviewedAt: string | null;
}

/** What the answer card shows: an AskResponse plus the question that was asked. */
export interface AnswerView extends AskResponse {
  question: string;
}

/** Converts a saved record into the same shape /api/ask returns. */
export function fromRecord(r: AnswerRecord): AnswerView {
  return {
    id: r.id,
    question: r.question,
    status: r.status,
    responseTimeMs: r.responseTimeMs,
    answer: {
      text: r.reviewedAnswer ?? r.answer,
      citations: r.citations ?? [],
      confidence: r.confidence,
      needsReview: r.needsReview,
      reviewReason: r.reviewReason,
    },
  };
}
