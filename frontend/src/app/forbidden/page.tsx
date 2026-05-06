import Link from "next/link";
import { buttonVariants } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";

/**
 * Schermata 403 grafica (non un crash).
 *
 * PERCHÉ una pagina dedicata invece del solo redirect a /:
 * l'utente capisce esplicitamente perché non vede la risorsa, e mantiene
 * la sessione attiva senza essere costretto a rilogginarsi.
 */
export default function ForbiddenPage() {
  return (
    <main className="flex min-h-screen items-center justify-center px-4">
      <Card className="w-full max-w-md text-center">
        <CardHeader>
          <CardTitle className="text-3xl">Access Denied</CardTitle>
          <CardDescription>
            Il tuo ruolo non è autorizzato ad accedere a questa risorsa (HTTP 403).
          </CardDescription>
        </CardHeader>
        <CardContent className="flex justify-center gap-2">
          <Link
            href="/dashboard"
            className={buttonVariants({ variant: "outline" })}
          >
            Torna alla dashboard
          </Link>
          <Link href="/" className={buttonVariants()}>
            Home
          </Link>
        </CardContent>
      </Card>
    </main>
  );
}
