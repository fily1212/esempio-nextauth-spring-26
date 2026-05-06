/**
 * Module augmentation per Auth.js v5.
 *
 * PERCHÉ aumentare i tipi:
 * Di default Session.user contiene solo name/email/image. Noi vogliamo
 * propagare l'id, i ruoli e il bearer del backend Spring. Senza augmentation,
 * TypeScript ci darebbe `any` su session.backendToken — perdendo il valore
 * dello strict mode.
 */
import "next-auth";
import "next-auth/jwt";

declare module "next-auth" {
  interface Session {
    backendToken: string;
    user: {
      id: string;
      email: string;
      roles: string[];
    };
    expiresInMs: number;
  }

  interface User {
    id: string;
    email: string;
    roles: string[];
    backendToken: string;
    expiresInMs: number;
  }
}

declare module "next-auth/jwt" {
  interface JWT {
    id?: string;
    email?: string;
    roles?: string[];
    backendToken?: string;
    expiresInMs?: number;
  }
}
