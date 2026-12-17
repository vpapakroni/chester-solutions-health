import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { AnswerCard } from './answer-card/answer-card';
import { AssistantApiService } from './assistant-api.service';
import { errorMessage } from './errors';
import { AnswerRecord, AnswerView, fromRecord } from './models';
import { RecentList } from './recent-list/recent-list';

const EXAMPLES = [
  'What are the warnings for Advil?',
  'How should ibuprofen be taken?',
  'What are the warnings for Entresto?',
  'What are the side effects of zzzfakedrug?',
];

@Component({
  selector: 'app-root',
  imports: [FormsModule, AnswerCard, RecentList],
  templateUrl: './app.html',
})
export class App implements OnInit {
  private readonly api = inject(AssistantApiService);

  protected readonly examples = EXAMPLES;
  protected readonly question = signal('');
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  /** Answer shown in the card: a new one, or one opened from Recent answers. */
  protected readonly result = signal<AnswerView | null>(null);
  protected readonly recent = signal<AnswerRecord[]>([]);

  ngOnInit(): void {
    this.loadRecent();
  }

  loadRecent(): void {
    this.api.recent().subscribe({
      next: (items) => this.recent.set(items),
      error: () => {}, // the list is optional; the ask box still works
    });
  }

  ask(event?: Event): void {
    event?.preventDefault();
    const q = this.question().trim();
    if (!q || this.loading()) return;

    this.loading.set(true);
    this.error.set(null);
    this.result.set(null);
    this.api
      .ask(q)
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (res) => {
          this.result.set({ ...res, question: q });
          this.loadRecent();
        },
        error: (err) => this.error.set(errorMessage(err)),
      });
  }

  onKeydown(event: KeyboardEvent): void {
    if (event.key === 'Enter' && !event.shiftKey) this.ask(event);
  }

  openRecent(record: AnswerRecord): void {
    this.error.set(null);
    this.result.set(fromRecord(record));
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }
}
