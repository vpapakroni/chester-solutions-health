// All calls to the Spring Boot assistant-api.
const API_BASE = import.meta.env.VITE_API_BASE ?? "http://localhost:8080/api";

async function request(path, options = {}) {
  const res = await fetch(`${API_BASE}${path}`, {
    headers: { "Content-Type": "application/json" },
    ...options,
  });
  if (!res.ok) {
    const text = await res.text();
    throw new Error(`${res.status}: ${text || res.statusText}`);
  }
  return res.json();
}

/** POST /api/ask -> { id, answer: { text, citations, confidence, needsReview, reviewReason }, status, responseTimeMs } */
export function ask(question) {
  return request("/ask", { method: "POST", body: JSON.stringify({ question }) });
}

/** POST /api/answers/{id}/review with action APPROVE | EDIT | REJECT */
export function review(id, action, editedAnswer) {
  return request(`/answers/${id}/review`, {
    method: "POST",
    body: JSON.stringify({ action, editedAnswer }),
  });
}

/** GET /api/answers/recent -> latest 20 saved answers */
export function recentAnswers() {
  return request("/answers/recent");
}
