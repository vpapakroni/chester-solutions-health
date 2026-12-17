# Chester Solution Health: Angular frontend

An Angular 22 client for `assistant-api`. It has the same features as the React app in `../frontend`: a question box with example questions, an answer card with confidence and status badges and cited FDA label quotes, Approve/Edit/Reject review actions, and a list of recent answers.

## Tech

- Angular 22 with standalone components and signals (`signal`, `computed`, `linkedSignal`, `input`, `output`)
- New control flow (`@if`, `@for`, `@let`)
- `HttpClient` in an injectable `AssistantApiService`, using typed models that match the Spring Boot records
- Unit tests with Vitest and `HttpTestingController`

## Structure

```
src/app/
  app.ts / app.html              Ask page: question form, loading and error states
  answer-card/                   Answer, citations and the review workflow
  recent-list/                   Latest 20 saved answers
  assistant-api.service.ts       POST /api/ask, POST /api/answers/{id}/review, GET /api/answers/recent
  models.ts                      Types for AskResponse, AssistantAnswer, AnswerRecord, ...
  section-label.pipe.ts          "warningsAndCautions" -> "Warnings and cautions"
  errors.ts                      HTTP error -> readable message
```

## Run

Start `assistant-api` on port 8080 first, then:

```bash
npm install
npm start          # http://localhost:4200
```

`proxy.conf.json` forwards `/api` to `http://localhost:8080`, so no CORS change is needed in the backend for development.

```bash
npm test           # unit tests
npm run build      # production build in dist/frontend-angular
```
