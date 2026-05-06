import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "DevNotes",
  description: "Appunti privati con autenticazione JWT",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="it">
      <body className="min-h-screen bg-background antialiased">{children}</body>
    </html>
  );
}
