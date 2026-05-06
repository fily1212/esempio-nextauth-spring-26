"use client";

import { logoutAction } from "@/app/actions";
import { Button } from "@/components/ui/button";

/**
 * Logout via Server Action: il cookie httpOnly può essere rimosso solo
 * lato server. Pulsante client che invoca un form action sul server.
 */
export function LogoutButton() {
  return (
    <form action={logoutAction}>
      <Button variant="outline" size="sm" type="submit">Logout</Button>
    </form>
  );
}
