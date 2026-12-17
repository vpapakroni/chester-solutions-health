import { HttpErrorResponse } from '@angular/common/http';

/** Turns an HTTP error into "status: message", like the React client does. */
export function errorMessage(err: unknown): string {
  if (err instanceof HttpErrorResponse) {
    const body = typeof err.error === 'string' ? err.error : err.error?.message;
    return `${err.status}: ${body || err.statusText || 'Request failed'}`;
  }
  return err instanceof Error ? err.message : String(err);
}
