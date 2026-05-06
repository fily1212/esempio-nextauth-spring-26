import Link from "next/link";
import { buttonVariants } from "@/components/ui/button";
import { auth } from "@/../auth";

/**
 * Landing pubblica.
 *
 * PERCHÉ chiamiamo auth() qui:
 * Possiamo personalizzare la CTA in base allo stato (loggato/non loggato)
 * lato server, evitando flash di UI errata che si avrebbero con un check
 * client-side.
 */
export default async function LandingPage() {
  const session = await auth();
  const isAdmin = session?.user.roles?.includes("ROLE_ADMIN");

  return (
    <main className="container mx-auto flex min-h-screen max-w-4xl flex-col items-center justify-center gap-8 px-4 py-16 text-center">
      <h1 className="text-5xl font-bold tracking-tight">DevNotes</h1>
      <p className="max-w-xl text-lg text-muted-foreground">
        Un esempio didattico di autenticazione e autorizzazione end-to-end con
        Next.js 16, Auth.js v5, Spring Boot e JWT stateless.
      </p>

      <div className="flex flex-wrap justify-center gap-3">
        {!session && (
          <Link href="/login" className={buttonVariants({ size: "lg" })}>
            Accedi
          </Link>
        )}
        {session && (
          <>
            <Link href="/dashboard" className={buttonVariants({ size: "lg" })}>
              Vai alla dashboard
            </Link>
            {isAdmin && (
              <Link
                href="/admin"
                className={buttonVariants({ size: "lg", variant: "outline" })}
              >
                Pannello admin
              </Link>
            )}
          </>
        )}
      </div>

      {session && (
        <p className="text-sm text-muted-foreground">
          Loggato come <span className="font-medium">{session.user.email}</span>{" "}
          ({session.user.roles?.join(", ")})
        </p>
      )}
    </main>
  );
}
