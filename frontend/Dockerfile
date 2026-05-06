# Frontend — Dockerfile multistage per Next.js (output: standalone)
#
# PERCHÉ tre stage:
#  1. deps    → installa le dipendenze (cache se package.json non cambia).
#  2. builder → esegue `next build` con NEXT_PUBLIC_* fissati a build-time.
#  3. runner  → immagine slim con SOLO il bundle standalone + static.
# Il risultato è un'immagine di poche centinaia di MB invece di gigabyte.

# ---- Stage 1: dependencies ----
FROM node:20-alpine AS deps
WORKDIR /app
COPY package.json .npmrc* ./
# npm install (no lockfile in questo template didattico). In un progetto
# reale: COPY package-lock.json + npm ci per build deterministiche.
#
# PERCHÉ --legacy-peer-deps:
# next-auth@5 beta dichiara peer Next 14/15 ma è compatibile in pratica con
# Next 16 (lo stesso flag è usato dai template ufficiali Auth.js finché la
# beta non aggiorna il peer range). In alternativa si potrebbe pinare un
# beta più recente che supporti Next 16.
RUN npm install --no-audit --no-fund --legacy-peer-deps

# ---- Stage 2: build ----
FROM node:20-alpine AS builder
WORKDIR /app

# NEXT_PUBLIC_* sono inlined nel bundle a build time → li accettiamo come ARG.
ARG NEXT_PUBLIC_API_URL
ENV NEXT_PUBLIC_API_URL=${NEXT_PUBLIC_API_URL}

COPY --from=deps /app/node_modules ./node_modules
COPY . .

# Disabilita la telemetria nei builds CI/Docker.
ENV NEXT_TELEMETRY_DISABLED=1
RUN npm run build

# ---- Stage 3: runtime ----
FROM node:20-alpine AS runner
WORKDIR /app

ENV NODE_ENV=production
ENV NEXT_TELEMETRY_DISABLED=1

# Utente non-root: stesso principio del backend.
RUN addgroup -S nodejs && adduser -S nextjs -G nodejs

# output: "standalone" produce .next/standalone con un server.js minimale
# che importa solo le dependencies necessarie.
COPY --from=builder --chown=nextjs:nodejs /app/.next/standalone ./
COPY --from=builder --chown=nextjs:nodejs /app/.next/static ./.next/static
COPY --from=builder --chown=nextjs:nodejs /app/public ./public

USER nextjs

EXPOSE 3000
ENV PORT=3000
ENV HOSTNAME=0.0.0.0

CMD ["node", "server.js"]
