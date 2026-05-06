import NextAuth from "next-auth";
import Credentials from "next-auth/providers/credentials";
import { z } from "zod";

/**
 * Configurazione centrale di Auth.js v5.
 *
 * Architettura del flusso (PERCHÉ):
 * 1. L'utente invia email+password al Credentials provider.
 * 2. authorize() chiama il backend Spring (POST /api/auth/login) e riceve
 *    un JWT firmato.
 * 3. Il callback jwt() salva il JWT del backend dentro il JWT di Auth.js
 *    (quello che andrà nel cookie httpOnly). PERCHÉ non mandiamo il JWT del
 *    backend al browser nudo: tenerlo nel cookie httpOnly impedisce a
 *    JavaScript lato client di leggerlo (mitigazione XSS).
 * 4. session() espone il bearer ai Server Component che lo passano al
 *    backend nelle fetch protette.
 *
 * Ruoli dei due "JWT":
 *  - JWT_SPRING: firmato dal backend, verificato dal backend, usato come
 *    bearer per ogni chiamata API.
 *  - JWT_AUTHJS: firmato e verificato SOLO da Next.js, vive nel cookie di
 *    sessione, contiene il JWT_SPRING come campo opaco. Il browser non lo
 *    decodifica mai.
 */

const credentialsSchema = z.object({
  email: z.string().email(),
  password: z.string().min(1),
});

const backendBaseUrl =
  process.env.BACKEND_INTERNAL_URL ?? "http://localhost:8080";

export const { handlers, signIn, signOut, auth } = NextAuth({
  // Cookie di sessione firmato col secret. Strategy "jwt" è la sola
  // disponibile senza un adapter DB — perfetta per noi.
  session: { strategy: "jwt" },

  // Pagina custom invece di quella di default di Auth.js: vogliamo controllo
  // totale su look & feel.
  pages: { signIn: "/login" },

  trustHost: true, // Necessario in container/proxy: Auth.js valida l'host header.

  providers: [
    Credentials({
      name: "credentials",
      credentials: {
        email: { label: "Email", type: "email" },
        password: { label: "Password", type: "password" },
      },
      async authorize(rawCredentials) {
        // Valida lato server prima di toccare la rete. Niente fiducia nei dati
        // del client.
        const parsed = credentialsSchema.safeParse(rawCredentials);
        if (!parsed.success) return null;

        const res = await fetch(`${backendBaseUrl}/api/auth/login`, {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(parsed.data),
          // PERCHÉ no-store: la response contiene un token sensibile.
          // Mai cacheable.
          cache: "no-store",
        });

        if (!res.ok) {
          // Ritornare null fa sì che Auth.js sollevi CredentialsSignin.
          // Il frontend mostrerà un messaggio generico.
          return null;
        }

        const data = (await res.json()) as {
          token: string;
          userId: number;
          email: string;
          roles: string[];
          expiresInMs: number;
        };

        // L'oggetto ritornato da authorize finisce nel callback jwt().
        return {
          id: String(data.userId),
          email: data.email,
          roles: data.roles,
          backendToken: data.token,
          expiresInMs: data.expiresInMs,
        };
      },
    }),
  ],

  callbacks: {
    /**
     * Eseguito ad OGNI richiesta autenticata: il primo "user" è popolato
     * solo subito dopo authorize, le richieste successive ricevono solo
     * il token già firmato.
     */
    async jwt({ token, user }) {
      if (user) {
        // PERCHÉ il `?? undefined`:
        // I tipi base di Auth.js dichiarano `email: string | null | undefined`.
        // Il nostro JWT augmented vuole `string | undefined`. Convertiamo
        // null → undefined per soddisfare lo strict mode di TypeScript.
        token.id = user.id ?? undefined;
        token.email = user.email ?? undefined;
        token.roles = user.roles;
        token.backendToken = user.backendToken;
        token.expiresInMs = user.expiresInMs;
      }
      return token;
    },

    /**
     * Trasferisce dal token JWT al Session object lato server.
     * I Server Component leggono `await auth()` e ottengono backendToken
     * pronto per essere inoltrato a Spring.
     */
    async session({ session, token }) {
      if (token.id) session.user.id = token.id;
      if (token.email) session.user.email = token.email;
      if (token.roles) session.user.roles = token.roles;
      if (token.backendToken) session.backendToken = token.backendToken;
      if (token.expiresInMs) session.expiresInMs = token.expiresInMs;
      return session;
    },

    /**
     * Hook usato dal middleware per decidere se richiedere il login.
     * Tenerlo qui (e non duplicare la logica nel middleware.ts) significa
     * un'unica fonte di verità sulle rotte protette.
     */
    authorized({ auth: session, request }) {
      const { pathname } = request.nextUrl;

      const isProtected =
        pathname.startsWith("/dashboard") || pathname.startsWith("/admin");

      if (!isProtected) return true;
      if (!session) return false;

      // Gate aggiuntivo per /admin: solo ROLE_ADMIN.
      if (pathname.startsWith("/admin")) {
        return session.user.roles?.includes("ROLE_ADMIN") ?? false;
      }
      return true;
    },
  },
});
