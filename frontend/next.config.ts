import type { NextConfig } from "next";

/**
 * PERCHÉ output "standalone":
 * Genera un bundle minimale (server.js + node_modules necessari) che il
 * Dockerfile multistage copia nello stage runtime: immagine ~10x più piccola
 * rispetto a un'install completa di Next.
 */
const nextConfig: NextConfig = {
  output: "standalone",
  reactStrictMode: true,
};

export default nextConfig;
