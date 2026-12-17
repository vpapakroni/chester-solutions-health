import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AnswerRecord, AskResponse, ReviewAction } from './models';

/**
 * All calls to the Spring Boot assistant-api.
 * In development, proxy.conf.json forwards /api to http://localhost:8080.
 */
@Injectable({ providedIn: 'root' })
export class AssistantApiService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api';

  /** POST /api/ask */
  ask(question: string): Observable<AskResponse> {
    return this.http.post<AskResponse>(`${this.base}/ask`, { question });
  }

  /** POST /api/answers/{id}/review with action APPROVE | EDIT | REJECT */
  review(id: number, action: ReviewAction, editedAnswer?: string): Observable<AnswerRecord> {
    return this.http.post<AnswerRecord>(`${this.base}/answers/${id}/review`, { action, editedAnswer });
  }

  /** GET /api/answers/recent: the latest 20 saved answers */
  recent(): Observable<AnswerRecord[]> {
    return this.http.get<AnswerRecord[]>(`${this.base}/answers/recent`);
  }
}
