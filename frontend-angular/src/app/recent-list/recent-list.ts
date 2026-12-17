import { LowerCasePipe } from '@angular/common';
import { Component, input, output } from '@angular/core';
import { AnswerRecord } from '../models';

/** The latest saved answers; clicking one opens it in the answer card. */
@Component({
  selector: 'app-recent-list',
  imports: [LowerCasePipe],
  templateUrl: './recent-list.html',
})
export class RecentList {
  readonly items = input<AnswerRecord[]>([]);
  readonly selectedId = input<number | undefined>();
  readonly selected = output<AnswerRecord>();
}
