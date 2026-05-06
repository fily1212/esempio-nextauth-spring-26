/**
 * Route handler dei callback OAuth/Credentials di Auth.js v5.
 *
 * PERCHÉ esiste come route catch-all:
 * Auth.js serve internamente endpoint come /api/auth/signin, /api/auth/csrf,
 * /api/auth/callback/credentials. L'oggetto `handlers` esportato da auth.ts
 * contiene { GET, POST }: destrutturarlo qui registra tutti questi endpoint
 * sotto un'unica route catch-all.
 */
import { handlers } from "@/../auth";

export const { GET, POST } = handlers;

// PERCHÉ "force-dynamic":
// I provider Credentials usano Node API (es. fetch verso il backend Spring).
// Marchiamo come dinamico per evitare che Next provi a renderizzarlo statico.
export const dynamic = "force-dynamic";
