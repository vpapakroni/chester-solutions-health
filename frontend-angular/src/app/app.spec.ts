import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { App } from './app';
import { AnswerRecord, AskResponse } from './models';

const record: AnswerRecord = {
  id: 7,
  question: 'What are the warnings for Advil?',
  answer: 'Original answer',
  citations: [{ drugName: 'Advil', section: 'warnings', quote: 'Stomach bleeding warning', verified: true }],
  confidence: 'MEDIUM',
  needsReview: true,
  reviewReason: 'Confidence is not HIGH',
  status: 'PENDING',
  reviewedAnswer: null,
  responseTimeMs: 8200,
  createdAt: '2026-12-17T10:00:00Z',
  reviewedAt: null,
};

describe('App', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads recent answers on start', async () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    http.expectOne('/api/answers/recent').flush([record]);
    await fixture.whenStable();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('h1')?.textContent).toContain('Chester Solution Health');
    expect(el.querySelector('.recent-q')?.textContent).toContain('warnings for Advil');
  });

  it('asks a question and shows the answer with its citations', async () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    http.expectOne('/api/answers/recent').flush([]);

    fixture.componentInstance['question'].set('What are the warnings for Advil?');
    fixture.componentInstance.ask();

    const req = http.expectOne('/api/ask');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ question: 'What are the warnings for Advil?' });
    const response: AskResponse = {
      id: 7,
      answer: {
        text: 'Advil can cause stomach bleeding.',
        citations: record.citations,
        confidence: 'HIGH',
        needsReview: false,
        reviewReason: null,
      },
      status: 'AUTO_APPROVED',
      responseTimeMs: 9100,
    };
    req.flush(response);
    http.expectOne('/api/answers/recent').flush([record]);
    await fixture.whenStable();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('.answer-text')?.textContent).toContain('stomach bleeding');
    expect(el.querySelector('.cite-head')?.textContent).toContain('Advil · Warnings');
    expect(el.querySelector('.review-banner')).toBeNull();
  });

  it('shows an error when the API fails', async () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    http.expectOne('/api/answers/recent').flush([]);

    fixture.componentInstance['question'].set('anything');
    fixture.componentInstance.ask();
    http.expectOne('/api/ask').flush('Claude is busy', { status: 503, statusText: 'Service Unavailable' });
    await fixture.whenStable();

    expect((fixture.nativeElement as HTMLElement).querySelector('.error')?.textContent).toContain(
      '503: Claude is busy',
    );
  });

  it('opens a recent answer and approves it', async () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    http.expectOne('/api/answers/recent').flush([record]);
    await fixture.whenStable();

    const el = fixture.nativeElement as HTMLElement;
    (el.querySelector('.recent-item') as HTMLButtonElement).click();
    await fixture.whenStable();
    expect(el.querySelector('.review-banner')?.textContent).toContain('Confidence is not HIGH');

    (el.querySelector('.review-actions button') as HTMLButtonElement).click();
    const req = http.expectOne('/api/answers/7/review');
    expect(req.request.body).toEqual({ action: 'APPROVE', editedAnswer: undefined });
    req.flush({ ...record, status: 'APPROVED' });
    http.expectOne('/api/answers/recent').flush([{ ...record, status: 'APPROVED' }]);
    await fixture.whenStable();

    expect(el.querySelector('.review-banner')).toBeNull();
    expect(el.querySelector('.card .status-approved')?.textContent).toContain('APPROVED');
  });
});
