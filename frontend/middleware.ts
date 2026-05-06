import { auth } from "@/../auth";
import { NextResponse } from "next/server";

/**
 * Middleware Edge.
 *
 * PERCHÉ middleware e non solo gate nei page server component:
 * Il middleware gira al bordo (edge) PRIMA che la pagina venga renderizzata.
 * Un utente non autenticato che chiede /dashboard riceve un redirect a /login
 * senza eseguire il render — niente fetch, niente sprechi.
 *
 * Le rotte protette sono dichiarate UNA volta in auth.ts (callback authorized).
 * Qui ci limitiamo a tradurre il "non autorizzato" in redirect coerente.
 */
export default auth((req) => {
  const { nextUrl, auth: session } = req;
  const pathname = nextUrl.pathname;

  const isProtected =
    pathname.startsWith("/dashboard") || pathname.startsWith("/admin");

  if (!isProtected) return NextResponse.next();

  if (!session) {
    // Salviamo la pagina richiesta per ritornarci dopo il login.
    const loginUrl = new URL("/login", nextUrl);
    loginUrl.searchParams.set("callbackUrl", pathname);
    return NextResponse.redirect(loginUrl);
  }

  if (pathname.startsWith("/admin") && !session.user.roles?.includes("ROLE_ADMIN")) {
    // Utente loggato ma senza il ruolo: 403 grafico, non un login loop.
    return NextResponse.redirect(new URL("/forbidden", nextUrl));
  }

  return NextResponse.next();
});

export const config = {
  // matcher esclude statici/API per ridurre invocazioni inutili dell'edge.
  matcher: ["/((?!api|_next/static|_next/image|favicon.ico).*)"],
};
