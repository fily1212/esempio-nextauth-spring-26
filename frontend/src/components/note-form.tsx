"use client";

import { useActionState } from "react";
import { useEffect, useRef } from "react";
import { createNoteAction, type CreateNoteState } from "@/app/actions";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { Alert } from "@/components/ui/alert";

/**
 * Form di creazione nota.
 *
 * PERCHÉ useActionState (React 19):
 * gestisce l'invocazione della Server Action con lo stato del risultato,
 * niente useState manuali per pending/error. Pattern raccomandato in Next 16.
 */
const initial: CreateNoteState = { status: "idle" };

export function NoteForm() {
  const [state, action, isPending] = useActionState(createNoteAction, initial);
  const formRef = useRef<HTMLFormElement>(null);

  useEffect(() => {
    if (state.status === "success") {
      formRef.current?.reset();
    }
  }, [state.status]);

  return (
    <form ref={formRef} action={action} className="space-y-4">
      <div className="space-y-2">
        <Label htmlFor="title">Titolo</Label>
        <Input id="title" name="title" required maxLength={255} placeholder="Titolo della nota" />
      </div>
      <div className="space-y-2">
        <Label htmlFor="content">Contenuto</Label>
        <Textarea id="content" name="content" required maxLength={10000} rows={4} placeholder="Scrivi qui..." />
      </div>

      {state.status === "error" && <Alert variant="destructive">{state.message}</Alert>}
      {state.status === "success" && (
        <Alert>Nota creata con successo.</Alert>
      )}

      <Button type="submit" disabled={isPending}>
        {isPending ? "Salvataggio..." : "Crea nota"}
      </Button>
    </form>
  );
}
