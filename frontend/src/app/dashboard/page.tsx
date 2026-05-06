import Link from "next/link";
import { redirect } from "next/navigation";
import { auth } from "@/../auth";
import { api, ApiError } from "@/lib/api";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Alert } from "@/components/ui/alert";
import { buttonVariants } from "@/components/ui/button";
import { NoteForm } from "@/components/note-form";
import { LogoutButton } from "@/components/logout-button";
import type { Note } from "@/types/note";

/**
 * Dashboard utente — Server Component.
 *
 * PERCHÉ Server Component:
 * la fetch verso il backend Spring usa il bearer della sessione. Eseguendola
 * server-side il token non transita mai dal browser e i dati arrivano già
 * renderizzati al client (no waterfall).
 *
 * PERCHÉ il redirect manuale anche col middleware:
 * difesa in profondità. Se il middleware fosse mal-configurato, questo
 * controllo previene comunque l'accesso non autenticato.
 */
export default async function DashboardPage() {
  const session = await auth();
  if (!session) redirect("/login?callbackUrl=/dashboard");

  let notes: Note[] = [];
  let fetchError: string | null = null;

  try {
    notes = await api.listMyNotes(session.backendToken);
  } catch (e) {
    if (e instanceof ApiError && e.status === 401) {
      // Token scaduto: forza re-login pulendo la sessione lato Auth.js.
      redirect("/login?callbackUrl=/dashboard");
    }
    fetchError = e instanceof Error ? e.message : "Errore inatteso";
  }

  const isAdmin = session.user.roles?.includes("ROLE_ADMIN");

  return (
    <main className="container mx-auto max-w-4xl px-4 py-10">
      <header className="mb-8 flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-bold">Le tue note</h1>
          <p className="text-sm text-muted-foreground">
            Loggato come {session.user.email} ({session.user.roles?.join(", ")})
          </p>
        </div>
        <div className="flex gap-2">
          {isAdmin && (
            <Link
              href="/admin"
              className={buttonVariants({ variant: "outline", size: "sm" })}
            >
              Pannello admin
            </Link>
          )}
          <LogoutButton />
        </div>
      </header>

      <section className="mb-10">
        <Card>
          <CardHeader>
            <CardTitle>Nuova nota</CardTitle>
            <CardDescription>Crea un appunto privato collegato al tuo account.</CardDescription>
          </CardHeader>
          <CardContent>
            <NoteForm />
          </CardContent>
        </Card>
      </section>

      {fetchError && <Alert variant="destructive">Errore: {fetchError}</Alert>}

      <section className="grid gap-4">
        {notes.length === 0 && !fetchError && (
          <p className="text-muted-foreground">Nessuna nota. Creane una qui sopra.</p>
        )}
        {notes.map((note) => (
          <Card key={note.id}>
            <CardHeader>
              <CardTitle className="text-xl">{note.title}</CardTitle>
              <CardDescription>
                {new Date(note.createdAt).toLocaleString("it-IT")}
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
