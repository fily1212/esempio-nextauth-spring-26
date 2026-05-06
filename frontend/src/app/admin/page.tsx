import Link from "next/link";
import { redirect } from "next/navigation";
import { auth } from "@/../auth";
import { api, ApiError } from "@/lib/api";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Alert } from "@/components/ui/alert";
import { buttonVariants } from "@/components/ui/button";
import { LogoutButton } from "@/components/logout-button";
import type { Note } from "@/types/note";

/**
 * Pannello admin — Server Component.
 *
 * Doppio gate (defense in depth):
 *  1. middleware.ts redirige a /forbidden chi non è ADMIN.
 *  2. Qui controlliamo di nuovo: anche se il middleware venisse aggirato,
 *     il render lato server non procederebbe.
 *
 * PERCHÉ catturiamo 403 anche dopo i gate:
 * il backend è la sola autorità sul claim del ruolo. Un client che modifica
 * il proprio cookie non può ingannare Spring; gestire un eventuale 403 con
 * grazia è comunque corretto.
 */
export default async function AdminPage() {
  const session = await auth();
  if (!session) redirect("/login?callbackUrl=/admin");
  if (!session.user.roles?.includes("ROLE_ADMIN")) redirect("/forbidden");

  let notes: Note[] = [];
  let fetchError: { status?: number; message: string } | null = null;

  try {
    notes = await api.listAllNotes(session.backendToken);
  } catch (e) {
    if (e instanceof ApiError) {
      if (e.status === 401) redirect("/login?callbackUrl=/admin");
      if (e.status === 403) redirect("/forbidden");
      fetchError = { status: e.status, message: e.message };
    } else {
      fetchError = { message: e instanceof Error ? e.message : "Errore inatteso" };
    }
  }

  return (
    <main className="container mx-auto max-w-5xl px-4 py-10">
      <header className="mb-8 flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-bold">Pannello Admin</h1>
          <p className="text-sm text-muted-foreground">
            Tutte le note del sistema, raggruppate per autore.
          </p>
        </div>
        <div className="flex gap-2">
          <Link
            href="/dashboard"
            className={buttonVariants({ variant: "outline", size: "sm" })}
          >
            Le mie note
          </Link>
          <LogoutButton />
        </div>
      </header>

      {fetchError && (
        <Alert variant="destructive">
          Errore {fetchError.status ?? ""}: {fetchError.message}
        </Alert>
      )}

      <section className="grid gap-4">
        {notes.length === 0 && !fetchError && (
          <p className="text-muted-foreground">Nessuna nota nel sistema.</p>
        )}
        {notes.map((note) => (
          <Card key={note.id}>
            <CardHeader>
              <CardTitle className="text-xl">{note.title}</CardTitle>
              <CardDescription>
                {note.authorEmail} · {new Date(note.createdAt).toLocaleString("it-IT")}
              </CardDescription>
            </CardHeader>
            <CardContent>
              <p className="whitespace-pre-wrap text-sm">{note.content}</p>
            </CardContent>
          </Card>
        ))}
      </section>
    </main>
  );
}
