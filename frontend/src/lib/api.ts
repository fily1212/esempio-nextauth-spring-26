import "server-only";
import type { Note } from "@/types/note";

/**
 * Helper di fetch server-side autenticato verso il backend Spring.
 *
 * PERCHÉ "server-only":
 * Importare questo modulo da un Client Component scatenerebbe un build
 * error: il bearer non DEVE finire nel bundle inviato al browser.
 *
 * PERCHÉ NON usiamo `fetch` direttamente nei page component:
 * centralizzare significa un solo punto in cui aggiungere bearer, gestire
 * 401/403 e applicare politiche cache.
 */

const backendBaseUrl =
  process.env.BACKEND_INTERNAL_URL ?? "http://localhost:8080";

export class ApiError extends Error {
  constructor(public status: number, message: string) {
    super(message);
  }
}

async function request<T>(path: string, token: string, init: RequestInit = {}): Promise<T> {
  const res = await fetch(`${backendBaseUrl}${path}`, {
    ...init,
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${token}`,
      ...(init.headers ?? {}),
    },
    // Le risposte autenticate non possono essere condivise tra utenti.
    // no-store evita che la cache di Next serva i dati di Alice a Bob.
    cache: "no-store",
  });

  if (!res.ok) {
    let message = `${res.status} ${res.statusText}`;
    try {
      const body = await res.json();
      if (body?.message) message = body.message;
    } catch {
      // body non JSON: ci accontentiamo dello status text.
    }
    throw new ApiError(res.status, message);
  }

  // 204 No Content: niente da deserializzare.
  if (res.status === 204) return undefined as T;
  return (await res.json()) as T;
}

export const api = {
  listMyNotes: (token: string) =>
    request<Note[]>("/api/notes", token),

  listAllNotes: (token: string) =>
    request<Note[]>("/api/admin/notes", token),

  createNote: (token: string, payload: { title: string; content: string }) =>
    request<Note>("/api/notes", token, {
      method: "POST",
      body: JSON.stringify(payload),
    }),
};
