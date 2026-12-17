[README.md](https://github.com/user-attachments/files/36113387/README.md)
# Chester Solution Health

**An AI assistant that answers questions about drugs using only official FDA drug labels, with every answer backed by exact quotes you can check.**

Built with Spring Boot, Spring AI, the Claude API, the Model Context Protocol (MCP), openFDA, and React.

> ⚠️ **Disclaimer:** This is a portfolio demo, not a medical product. Answers are summaries of FDA label text and are **not medical advice**. Always follow your doctor's or pharmacist's advice.

---

## What it does

Ask a question like *"What are the warnings for Entresto?"* and Chester Solution Health will:

1. **Look up the official FDA label** through a custom MCP server that wraps the openFDA API.
2. **Answer from the label only**: Claude writes a short answer and cites the label section and exact quote behind each key point.
3. **Verify its own citations**: plain Java code (no AI) checks that every quote appears word for word in the label section it names.
4. **Flag what needs a human**: low-confidence answers, unverified quotes, missing data, or risky questions (children, pregnancy, drug combinations, personal situations) are marked **Needs review**.
5. **Let a reviewer approve, edit, or reject** answers, and keep every answer and decision for auditing.

## Architecture

```mermaid
flowchart LR
    UI["React Ask page<br/>(Vite)"] -->|POST /api/ask| API["assistant-api<br/>Spring Boot + Spring AI"]
    API -->|prompt + tools| Claude["Claude API"]
    Claude -->|tool call: getDrugLabel| API
    API -->|MCP over stdio| MCP["openfda-mcp-server<br/>Spring AI MCP server"]
    MCP -->|HTTPS| FDA["openFDA<br/>drug label API"]
    API --> DB[("H2 database<br/>answers + reviews")]
    Desktop["Claude Desktop"] -.->|same MCP server| MCP
```

| Module | What it does |
|---|---|
| **`openfda-mcp-server`** | MCP server exposing a `getDrugLabel` tool. Calls openFDA, picks the label that best matches the requested product, returns the label sections, and caches results. Works with any MCP client (the app itself, or Claude Desktop). |
| **`assistant-api`** | REST API. Uses Spring AI's `ChatClient` with Claude and the MCP client to answer questions as structured JSON, verifies citations, applies review rules, and stores answers and reviews. |
| **`frontend`** | React single-page app: question box, answer card with confidence/status badges and cited quotes, review buttons, and a list of recent answers. |

## Key design decisions

- **Grounded answers only.** The system prompt forbids answering from memory; every statement must come from label text returned by the tool.
- **Structured output.** Claude's reply is mapped directly into a Java record (`text`, `citations`, `confidence`, `needsReview`, `reviewReason`), so the UI never parses free text.
- **Don't trust the model's self-assessment.** Code forces review when citations are missing, confidence isn't HIGH, or any quote fails verification, regardless of what the model says.
- **Citation verification.** A `CitationVerifier` re-fetches the label through MCP and checks each quote against the named section (ignoring case, whitespace, and quote styles).
- **Right product, not just a matching name.** openFDA returns many products for a name like "Advil" (Advil PM, Advil Dual Action, …). The MCP server fetches several candidates and scores them, preferring exact brand/generic matches and single-ingredient products, and returns the product name so mismatches are visible.
- **Prescription and OTC labels.** Prescription labels keep warnings in `boxed_warning` / `warnings_and_cautions`, while over-the-counter labels use `warnings`; the tool returns both formats.
- **Clear confidence rules.** HIGH = the label answers directly and is quoted; MEDIUM = partial or inferred across sections; LOW = not found, wrong product, tool error, or not covered.

## Tech stack

- **Backend:** Java 21, Spring Boot 4, Spring AI 2 (Anthropic model + MCP client/server starters), Spring Data JPA, H2
- **AI:** Claude (`claude-sonnet-5-5`) via the Anthropic API, Model Context Protocol
- **Data:** [openFDA drug label API](https://open.fda.gov/apis/drug/label/)
- **Frontend:** React, Vite

## Getting started

### Prerequisites

- Java 21
- Node.js 20+
- A free [openFDA API key](https://open.fda.gov/apis/authentication/)
- An [Anthropic API key](https://console.anthropic.com/) (workspace-scoped) with a few dollars of credit

### 1. Set environment variables

Windows (PowerShell), then restart your terminal/IDE:

```powershell
setx OPENFDA_API_KEY "your_openfda_key"
setx ANTHROPIC_API_KEY "your_anthropic_key"
```

macOS / Linux:

```bash
export OPENFDA_API_KEY=your_openfda_key
export ANTHROPIC_API_KEY=your_anthropic_key
```

### 2. Build the MCP server

```bash
cd openfda-mcp-server
./mvnw clean package          # Windows: .\mvnw.cmd clean package
```

This produces `target/openfda-mcp-server-0.0.1-SNAPSHOT.jar`.

### 3. Run the API

Open `assistant-api/src/main/resources/application.yml` and set the JAR path under `spring.ai.mcp.client.stdio.connections` to the JAR you just built. Then:

```bash
cd assistant-api
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

The API starts on `http://localhost:8080` and launches the MCP server automatically.

### 4. Run the frontend

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`.

### Optional: use the MCP server from Claude Desktop

In Claude Desktop, open **Settings → Developer → Edit Config** and add:

```json
{
  "mcpServers": {
    "chester-solution-health": {
      "command": "java",
      "args": ["-jar", "C:\\path\\to\\openfda-mcp-server\\target\\openfda-mcp-server-0.0.1-SNAPSHOT.jar"],
      "env": { "OPENFDA_API_KEY": "your_openfda_key" }
    }
  }
}
```

Restart Claude Desktop and ask *"What are the warnings for ibuprofen?"*.

## API

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/ask` | Body `{"question": "..."}`. Returns `{ id, answer: { text, citations, confidence, needsReview, reviewReason }, status, responseTimeMs }`. |
| `GET` | `/api/answers/recent` | Latest 20 saved answers. |
| `GET` | `/api/answers/pending` | Answers waiting for review. |
| `POST` | `/api/answers/{id}/review` | Body `{"action": "APPROVE" \| "EDIT" \| "REJECT", "editedAnswer": "..."}`. |

Example requests are in [`assistant-api/http/requests.http`](assistant-api/http/requests.http).

Answer statuses: `AUTO_APPROVED`, `PENDING`, `APPROVED`, `EDITED`, `REJECTED`.

## Example response

```json
{
  "id": 6,
  "answer": {
    "text": "Advil (ibuprofen) is an over-the-counter product, so its label has no boxed warning. ...",
    "citations": [
      {
        "drugName": "Advil",
        "section": "warnings",
        "quote": "Ibuprofen may cause a severe allergic reaction, especially in people allergic to aspirin."
      }
    ],
    "confidence": "HIGH",
    "needsReview": false,
    "reviewReason": ""
  },
  "status": "AUTO_APPROVED",
  "responseTimeMs": 7997
}
```

## Evaluation

_Coming soon:_ a set of test questions (easy, tricky, and invalid drug names) run through the full pipeline, with accuracy, tool-call correctness, and failure handling reported here.

## Project structure

```
chester-solutions-health/
├── openfda-mcp-server/   # MCP server: getDrugLabel tool, openFDA client, label matching, cache
├── assistant-api/        # REST API: Claude + MCP client, citation verifier, review workflow, H2
└── frontend/             # React Ask page
```

## Limitations and next steps

- **Latency:** answers take about 8–10 seconds (two model calls plus the openFDA lookup). Streaming responses or a faster model could reduce this.
- **One label per drug:** the best-matching label is used; manufacturers' labels for the same drug can differ.
- **Demo-grade storage and security:** H2 and no authentication. Production would use PostgreSQL/Azure SQL, reviewer logins, and a dedicated review queue.
- **More tools:** adverse event reports and recalls (openFDA) could be added as additional MCP tools.
- **Native citations:** Anthropic's built-in Citations feature could replace prompt-based citations.
- **Provider portability:** Spring AI makes it straightforward to swap Claude for another provider (e.g. Azure OpenAI) through configuration.

## Demo
https://github.com/user-attachments/assets/f19b13f6-f9cf-4542-a414-800c2b4860b7

## License

MIT
