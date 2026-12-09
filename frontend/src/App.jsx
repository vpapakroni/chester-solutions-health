import { useEffect, useState } from "react";
import { ask, recentAnswers, review } from "./api";
import "./App.css";

const EXAMPLES = [
  "What are the warnings for Advil?",
  "How should ibuprofen be taken?",
  "What are the warnings for Entresto?",
  "What are the side effects of zzzfakedrug?",
];

// Turns "warningsAndCautions" into "Warnings and cautions"
function sectionLabel(section) {
  if (!section) return "Unknown section";
  const words = section.replace(/([A-Z])/g, " $1").toLowerCase().trim();
  return words.charAt(0).toUpperCase() + words.slice(1);
}

// Converts a saved record from /api/answers/recent into the same shape /api/ask returns.
function fromRecord(r) {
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

export default function App() {
  const [question, setQuestion] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [result, setResult] = useState(null); // answer shown in the card (new or opened from Recent)
  const [recent, setRecent] = useState([]);

  const loadRecent = () => recentAnswers().then(setRecent).catch(() => {});
  useEffect(() => { loadRecent(); }, []);

  async function handleAsk(e) {
    e?.preventDefault();
    if (!question.trim() || loading) return;
    setLoading(true);
    setError(null);
    setResult(null);
    try {
      const res = await ask(question.trim());
      setResult({ ...res, question: question.trim() });
      loadRecent();
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  // Open a saved answer from the Recent list in the answer card.
  function openRecent(record) {
    setError(null);
    setResult(fromRecord(record));
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  return (
    <div className="page">
      <header className="header">
        <h1>Chester Solution Health</h1>
        <p className="tagline">Answers about drugs from official FDA labels, with sources you can check.</p>
      </header>

      <div className="disclaimer" role="note">
        For informational purposes only. This is not medical advice. Always follow your doctor's or pharmacist's advice.
      </div>

      <form className="ask" onSubmit={handleAsk}>
        <textarea
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === "Enter" && !e.shiftKey) handleAsk(e);
          }}
          placeholder="Ask about a drug, e.g. What are the warnings for Advil?"
          rows={3}
          disabled={loading}
        />
        <div className="ask-row">
          <div className="examples">
            {EXAMPLES.map((ex) => (
              <button type="button" key={ex} className="chip" onClick={() => setQuestion(ex)} disabled={loading}>
                {ex}
              </button>
            ))}
          </div>
          <button type="submit" className="primary" disabled={loading || !question.trim()}>
            {loading ? "Checking FDA labels…" : "Ask"}
          </button>
        </div>
      </form>

      {loading && <div className="loading">Looking up the FDA label and writing an answer. This takes about 10 seconds.</div>}
      {error && <div className="error">Something went wrong: {error}</div>}
      {result && <AnswerCard key={result.id} result={result} onReviewed={loadRecent} />}

      <RecentList items={recent} selectedId={result?.id} onSelect={openRecent} />
    </div>
  );
}

function AnswerCard({ result, onReviewed }) {
  const { id, answer, responseTimeMs } = result;
  const [status, setStatus] = useState(result.status);
  const [editing, setEditing] = useState(false);
  const [editText, setEditText] = useState(answer.text);
  const [shownText, setShownText] = useState(answer.text);
  const [busy, setBusy] = useState(false);

  async function act(action) {
    setBusy(true);
    try {
      const saved = await review(id, action, action === "EDIT" ? editText : undefined);
      setStatus(saved.status);
      if (action === "EDIT") {
        setShownText(editText);
        setEditing(false);
      }
      onReviewed();
    } finally {
      setBusy(false);
    }
  }

  const pending = status === "PENDING";

  return (
    <section className="card">
      {result.question && <p className="card-question">{result.question}</p>}
      <div className="card-meta">
        <span className={`badge conf-${answer.confidence?.toLowerCase()}`}>Confidence: {answer.confidence}</span>
        <span className={`badge status-${status.toLowerCase()}`}>{status.replace("_", " ")}</span>
        <span className="muted">#{id} · {(responseTimeMs / 1000).toFixed(1)}s</span>
      </div>

      {pending && (
        <div className="review-banner">
          <strong>Needs review:</strong> {answer.reviewReason || "Flagged for a human check."}
          <div className="review-actions">
            <button onClick={() => act("APPROVE")} disabled={busy}>Approve</button>
            <button onClick={() => setEditing(true)} disabled={busy || editing}>Edit</button>
            <button className="danger" onClick={() => act("REJECT")} disabled={busy}>Reject</button>
          </div>
        </div>
      )}

      {editing ? (
        <div className="edit">
          <textarea value={editText} onChange={(e) => setEditText(e.target.value)} rows={10} />
          <div className="review-actions">
            <button className="primary" onClick={() => act("EDIT")} disabled={busy || !editText.trim()}>Save edit</button>
            <button onClick={() => setEditing(false)} disabled={busy}>Cancel</button>
          </div>
        </div>
      ) : (
        <p className={`answer-text ${status === "REJECTED" ? "rejected" : ""}`}>{shownText}</p>
      )}

      {answer.citations?.length > 0 && (
        <div className="citations">
          <h3>Sources from the FDA label</h3>
          <ol>
            {answer.citations.map((c, i) => (
              <li key={i}>
                <span className="cite-head">
                  {c.drugName} · {sectionLabel(c.section)}
                  {c.verified === true && <span className="verified"> ✓ verified in label</span>}
                  {c.verified === false && <span className="unverified"> ✗ not found in label</span>}
                </span>
                <blockquote>“{c.quote}”</blockquote>
              </li>
            ))}
          </ol>
        </div>
      )}

      <p className="footnote">Label information only, not medical advice. Consult a doctor or pharmacist.</p>
    </section>
  );
}

function RecentList({ items, selectedId, onSelect }) {
  if (!items.length) return null;
  return (
    <section className="recent">
      <h2>Recent answers</h2>
      <p className="muted">Click an answer to open it. Pending answers can be approved, edited or rejected.</p>
      <ul>
        {items.map((r) => (
          <li key={r.id}>
            <button
              type="button"
              className={`recent-item ${r.id === selectedId ? "selected" : ""}`}
              onClick={() => onSelect(r)}
            >
              <span className={`badge status-${r.status.toLowerCase()}`}>{r.status.replace("_", " ")}</span>
              <span className="recent-q">{r.question}</span>
              <span className="muted">{r.confidence}</span>
            </button>
          </li>
        ))}
      </ul>
    </section>
  );
}
