import { DecimalPipe, LowerCasePipe } from '@angular/common';
import { Component, computed, inject, input, linkedSignal, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { AssistantApiService } from '../assistant-api.service';
import { errorMessage } from '../errors';
import { AnswerView, ReviewAction } from '../models';
import { SectionLabelPipe } from '../section-label.pipe';

/** Shows one answer with its badges, citations and the approve/edit/reject review actions. */
@Component({
  selector: 'app-answer-card',
  imports: [FormsModule, DecimalPipe, LowerCasePipe, SectionLabelPipe],
  templateUrl: './answer-card.html',
})
export class AnswerCard {
  private readonly api = inject(AssistantApiService);

  readonly result = input.required<AnswerView>();
  /** Emitted after a review is saved, so the parent can refresh the Recent list. */
  readonly reviewed = output<void>();

  // linkedSignal resets this local state whenever a different answer is passed in.
  protected readonly status = linkedSignal(() => this.result().status);
  protected readonly shownText = linkedSignal(() => this.result().answer.text);
  protected readonly editText = linkedSignal(() => this.result().answer.text);
  protected readonly editing = linkedSignal({ source: this.result, computation: () => false });
  protected readonly reviewError = linkedSignal<AnswerView, string | null>({
    source: this.result,
    computation: () => null,
  });
  protected readonly busy = signal(false);

  protected readonly pending = computed(() => this.status() === 'PENDING');
  protected readonly statusLabel = computed(() => this.status().replace('_', ' '));

  act(action: ReviewAction): void {
    const edited = action === 'EDIT' ? this.editText() : undefined;
    this.busy.set(true);
    this.reviewError.set(null);
    this.api
      .review(this.result().id, action, edited)
      .pipe(finalize(() => this.busy.set(false)))
      .subscribe({
        next: (saved) => {
          this.status.set(saved.status);
          if (action === 'EDIT') {
            this.shownText.set(edited!);
            this.editing.set(false);
          }
          this.reviewed.emit();
        },
        error: (err) => this.reviewError.set(errorMessage(err)),
      });
  }
}
