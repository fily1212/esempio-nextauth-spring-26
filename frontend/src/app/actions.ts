"use server";

import { revalidatePath } from "next/cache";
import { z } from "zod";
import { auth, signOut } from "@/../auth";
import { api, ApiError } from "@/lib/api";

/**
 * Server Action per la creazione di una nota.
 *
 * PERCHÉ Server Action invece di un endpoint API custom:
 * niente boilerplate di route handler/JSON parsing, accesso diretto alla
 * sessione via auth(), revalidatePath integrato. È il pattern idiomatico
 * di Next.js 16 per le mutation.
 */

const createNoteSchema = z.object({
  title: z.string().trim().min(1).max(255),
  content: z.string().trim().min(1).max(10_000),
});

export type CreateNoteState =
  | { status: "idle" }
  | { status: "success" }
  | { status: "error"; message: string };

export async function createNoteAction(
  _prev: CreateNoteState,
  formData: FormData
): Promise<CreateNoteState> {
  const session = await auth();
  // Difesa in profondità: il middleware blocca già /dashboard, ma la action
  // potrebbe essere invocata da contesti diversi. Mai fidarsi del solo gate
  // più esterno.
  if (!session?.backendToken) {
    return { status: "error", message: "Sessione scaduta. Effettua nuovamente il login." };
  }

  const parsed = createNoteSchema.safeParse({
    title: formData.get("title"),
    content: formData.get("content"),
  });
  if (!parsed.success) {
    return { status: "error", message: "Dati non validi: titolo e contenuto sono obbligatori." };
  }

  try {
    await api.createNote(session.backendToken, parsed.data);
  } catch (e) {
    if (e instanceof ApiError) {
      if (e.status === 401) {
        return { status: "error", message: "Token non valido o scaduto." };
      }
      return { status: "error", message: e.message };
    }
    return { status: "error", message: "Errore di rete." };
  }

  // Invalida la cache della dashboard: la nuova nota apparirà al refresh
  // automatico del Server Component.
  revalidatePath("/dashboard");
  return { status: "success" };
}

export async function logoutAction() {
  await signOut({ redirectTo: "/" });
}
