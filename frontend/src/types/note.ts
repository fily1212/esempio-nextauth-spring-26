/**
 * Mirror del NoteDto del backend.
 * Tenere il tipo qui (non importarlo da una fantomatica libreria condivisa)
 * mantiene il frontend autonomo e il contratto API esplicito.
 */
export interface Note {
  id: number;
  userId: number;
  authorEmail: string;
  title: string;
  content: string;
  createdAt: string; // ISO-8601 (OffsetDateTime serializzato)
}
