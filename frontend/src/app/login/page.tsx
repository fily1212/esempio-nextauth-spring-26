import { redirect } from "next/navigation";
import { auth } from "@/../auth";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { LoginForm } from "@/components/login-form";

/**
 * Pagina /login.
 *
 * PERCHÉ il check di sessione lato server:
 * Un utente già loggato che torna su /login viene rispedito direttamente
 * a /dashboard, senza render del form. Migliora UX e previene loop.
 */
export default async function LoginPage() {
  const session = await auth();
  if (session) redirect("/dashboard");

  return (
    <main className="flex min-h-screen items-center justify-center px-4">
      <Card className="w-full max-w-md">
        <CardHeader>
          <CardTitle>Accedi a DevNotes</CardTitle>
          <CardDescription>
            Usa le credenziali di test fornite dal docente.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <LoginForm />

          <div className="mt-6 rounded-md border bg-muted p-3 text-xs text-muted-foreground">
            <p className="font-medium">Credenziali di test</p>
            <ul className="mt-1 space-y-0.5">
              <li>admin@devnotes.com / password123 (ROLE_ADMIN)</li>
              <li>user@devnotes.com / password123 (ROLE_USER)</li>
            </ul>
          </div>
        </CardContent>
      </Card>
    </main>
  );
}
