# DevNotes — Auth & RBAC end-to-end (Next.js + Spring Boot + JWT)

> Progetto didattico **production-grade** per una lezione avanzata di
> Programmazione Web. Mostra l'integrazione **stateless** tra un frontend
> Next.js 16.2 (App Router + Auth.js v5) e un backend Spring Boot 3.3 protetto
> da JWT, con autorizzazione basata sui ruoli (`ROLE_USER`, `ROLE_ADMIN`).

---

## 1. Indice

1. [Architettura](#2-architettura)
2. [Flusso del JWT (passo passo)](#3-flusso-del-jwt-passo-passo)
3. [Prerequisiti](#4-prerequisiti)
4. [Quick start (Docker)](#5-quick-start-docker)
5. [Credenziali di test](#6-credenziali-di-test)
6. [API del backend](#7-api-del-backend)
7. [Sviluppo locale (senza Docker)](#8-sviluppo-locale-senza-docker)
8. [Struttura del progetto](#9-struttura-del-progetto)
9. [Decisioni architetturali chiave](#10-decisioni-architetturali-chiave)
10. [Note di sicurezza](#11-note-di-sicurezza)

---

## 2. Architettura

```
                ┌────────────────────┐         POST /api/auth/login
                │  Browser (utente)  │ ───────────────┐
                └─────────┬──────────┘                │
                          │ cookie httpOnly           │
                          │ (sessione Auth.js)        ▼
                ┌─────────┴──────────┐         ┌────────────────────┐
                │  Next.js 16.2.4    │ ◀──────▶│  Spring Boot 3.3   │
                │  (Auth.js v5,      │  bearer │  (Spring Security, │
                │   Server Comp.)    │  JWT    │   JWT, JPA)        │
                └─────────┬──────────┘         └─────────┬──────────┘
                          │                              │
                          │  rete Docker "devnotes-net"  │
                          ▼                              ▼
                                       ┌────────────────────┐
                                       │   PostgreSQL 16    │
                                       └────────────────────┘
```

Tre container, una rete bridge dedicata. Il browser parla **solo** col
frontend (3000). Il backend (8080) è esposto solo per ispezione/Postman.

---

## 3. Flusso del JWT (passo passo)

Il punto chiave per la lezione: **due "JWT" coesistono**, ognuno con un ruolo
distinto, e capire la differenza è essenziale.

| Token | Firmatario | Verificatore | Trasporto | Ciclo di vita |
|---|---|---|---|---|
| **JWT_SPRING** | Backend Spring | Backend Spring | `Authorization: Bearer …` | 1 ora (configurabile) |
| **JWT_AUTHJS** | Frontend Next.js | Frontend Next.js | Cookie httpOnly `authjs.session-token` | Stessa durata della sessione |

### Sequenza completa di un login

```
1. Browser            ──POST /api/auth/callback/credentials──▶  Next.js
   (form /login)                                                (Auth.js Credentials provider)

2. Next.js            ──POST /api/auth/login───────────────▶   Spring Boot
   (authorize())                                                (AuthController)

3. Spring             ── valida bcrypt(password) ─▶ DaoAuthenticationProvider
                      ── genera JWT_SPRING (HS256, sub=userId, claim roles)

4. Spring             ──200 { token, userId, roles, email }──▶ Next.js

5. Next.js            ── salva JWT_SPRING dentro JWT_AUTHJS (callback jwt())
                      ── firma JWT_AUTHJS col proprio AUTH_SECRET
                      ── emette cookie httpOnly al browser

6. Browser            ◀────────── Set-Cookie: authjs.session-token …
```

### Ogni richiesta a una rotta protetta

```
1. Browser            ── GET /dashboard (con cookie) ──▶ Edge middleware
                      ── verifica firma JWT_AUTHJS, controlla rotta autorizzata

2. Server Component   ── auth() → estrae backendToken (= JWT_SPRING)
                      ── fetch(/api/notes, Authorization: Bearer JWT_SPRING)

3. Spring             ── JwtAuthenticationFilter: parseAndValidate(JWT_SPRING)
                      ── popola SecurityContext con AppUserPrincipal { id, roles }
                      ── @PreAuthorize / matcher autorizzano

4. Spring             ── ritorna JSON delle note dell'utente filtrato per id

5. Next.js            ── renderizza HTML al browser
```

**Perché due JWT invece di uno?**
- **JWT_SPRING** è il bearer "vero", emesso e validato dal backend. Spring è
  l'unica autorità sui ruoli e sull'identità.
- **JWT_AUTHJS** è il "wrapper" del cookie httpOnly. Tenere il JWT_SPRING
  dentro un cookie httpOnly impedisce a JavaScript lato client di leggerlo
  (mitigazione **XSS**). Auth.js fornisce gestione del cookie, CSRF token,
  rotazione e API uniformi.

---

## 4. Prerequisiti

- **Docker** ≥ 24 e **Docker Compose** (plugin v2)
- Per sviluppo locale (opzionale): **Java 21**, **Maven 3.9+**, **Node.js 20+**, **PostgreSQL 16**

---

## 5. Quick start (Docker)

Dalla cartella radice del progetto:

```bash
docker compose up --build
```

Al primo avvio:
- `db/init.sql` crea schema + utenti mock + note di esempio.
- Spring valida lo schema (`ddl-auto: validate`) e si avvia su `:8080`.
- Next.js builda e serve l'app su `:3000`.

Apri http://localhost:3000

Per ripartire da zero (DB pulito):
```bash
docker compose down -v && docker compose up --build
```

---

## 6. Credenziali di test

| Email | Password | Ruoli |
|---|---|---|
| `admin@devnotes.com` | `password123` | `ROLE_ADMIN`, `ROLE_USER` |
| `user@devnotes.com`  | `password123` | `ROLE_USER` |

Le password sono memorizzate come hash **bcrypt** (cost 10) — mai in chiaro.

---

## 7. API del backend

| Metodo | Path | Auth | Ruolo | Descrizione |
|---|---|---|---|---|
| POST | `/api/auth/login` | pubblico | — | Ritorna JWT firmato |
| GET  | `/api/notes` | bearer | qualsiasi autenticato | Note dell'utente loggato |
| POST | `/api/notes` | bearer | qualsiasi autenticato | Crea nota (autore = subject del JWT) |
| GET  | `/api/admin/notes` | bearer | `ROLE_ADMIN` | Tutte le note del sistema |

### Esempio curl

```bash
# 1. login
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"user@devnotes.com","password":"password123"}' | jq -r .token)

# 2. lista note dell'utente
curl http://localhost:8080/api/notes -H "Authorization: Bearer $TOKEN"

# 3. crea nota
curl -X POST http://localhost:8080/api/notes \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"title":"Test","content":"Hello"}'

# 4. tentativo da user → 403 Forbidden
curl -i http://localhost:8080/api/admin/notes -H "Authorization: Bearer $TOKEN"
```

---

## 8. Sviluppo locale (senza Docker)

### Backend

```bash
cd backend
# DB: porta 5432 con utente devnotes/devnotes_pwd già attivo
mvn spring-boot:run
```

### Frontend

```bash
cd frontend
cp .env.example .env.local
# imposta BACKEND_INTERNAL_URL=http://localhost:8080
npm install
npm run dev
```

---

## 9. Struttura del progetto

```
.
├── docker-compose.yml          # Orchestrazione 3 servizi + rete dedicata
├── db/
│   └── init.sql                # Schema + seed utenti/note
├── backend/
│   ├── Dockerfile              # Multistage: maven build → JRE alpine
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/devnotes/
│       │   ├── DevnotesApplication.java
│       │   ├── config/SecurityConfig.java        # Stateless, CSRF off, CORS
│       │   ├── security/
│       │   │   ├── JwtService.java               # Firma e parsing HS256
│       │   │   ├── JwtAuthenticationFilter.java  # Filter OncePerRequest
│       │   │   ├── AppUserPrincipal.java         # UserDetails + id
│       │   │   └── CustomUserDetailsService.java
│       │   ├── entity/         # User, Role, Note (JPA)
│       │   ├── repository/     # Spring Data JPA
│       │   ├── service/        # AuthService, NoteService
│       │   ├── controller/     # AuthController, NoteController, AdminController
│       │   ├── dto/            # LoginRequest, LoginResponse, NoteDto, ...
│       │   └── exception/GlobalExceptionHandler.java
│       └── resources/application.yml
└── frontend/
    ├── Dockerfile              # Multistage: deps → build → runner standalone
    ├── package.json
    ├── auth.ts                 # Auth.js v5: provider + callback jwt/session
    ├── middleware.ts           # Edge gate /dashboard /admin
    └── src/
        ├── app/
        │   ├── layout.tsx
        │   ├── page.tsx                  # Landing pubblica
        │   ├── login/page.tsx            # Pagina di login
        │   ├── dashboard/page.tsx        # Server Component, fetch /api/notes
        │   ├── admin/page.tsx            # Server Component, fetch /api/admin/notes
        │   ├── forbidden/page.tsx        # Schermata 403
        │   ├── actions.ts                # Server Actions (createNote, logout)
        │   └── api/auth/[...nextauth]/route.ts
        ├── components/
        │   ├── ui/                       # Button, Input, Label, Card, Textarea, Alert
        │   ├── login-form.tsx            # RHF + Zod, gestione errori
        │   ├── note-form.tsx             # useActionState
        │   └── logout-button.tsx
        ├── lib/
        │   ├── utils.ts
        │   └── api.ts                    # Fetch server-side autenticato (server-only)
        └── types/
            ├── next-auth.d.ts            # Module augmentation tipizzata
            └── note.ts
```

---

## 10. Decisioni architetturali chiave

| Tema | Scelta | Perché |
|---|---|---|
| Sessioni | **Stateless** (`SessionCreationPolicy.STATELESS`) | API REST scalabili orizzontalmente, niente sticky session |
| CSRF | **Disabilitato** | Bearer header (non auto-inviato dal browser cross-site) ⇒ vettore CSRF non si applica |
| CORS | **Origin esplicita** (`http://localhost:3000`) | Mai `*` con credentials, riduce superficie d'attacco |
| Password | **BCrypt cost 10** | Hash lento by-design, mitiga brute-force e rainbow table |
| JWT | **HS256**, claim `sub`/`email`/`roles` | Subject = userId numerico (mai PII non necessaria) |
| User-enumeration | Stesso messaggio 401 per "utente inesistente" e "password sbagliata" | `BadCredentialsException` uniforme |
| RBAC | `@PreAuthorize` accanto al codice protetto | Regola visibile nel sito d'uso, meno error-prone delle matcher centralizzate |
| Cookie sessione | **httpOnly** (gestito da Auth.js) | XSS mitigation: il bearer non è leggibile da JS lato client |
| Identità nelle action | `userId` letto dal **SecurityContext** (non dal body) | Previene IDOR: un utente non può creare/leggere note "come un altro" |
| OSIV | **Disabilitato** (`spring.jpa.open-in-view: false`) | Forza la chiusura della sessione DB nei service, evita N+1 nascosti |
| ddl-auto | **`validate`** (lo schema lo gestisce SQL) | In produzione si usa Flyway/Liquibase; qui SQL puro per chiarezza |
| Container | **Multistage + utente non-root** | Immagini snelle, niente compilatori in runtime, niente UID 0 |

---

## 11. Note di sicurezza

Questo è codice **didattico**: production-grade nelle pattern, ma alcuni
dettagli vanno rafforzati per un deploy reale.

- **Secret in chiaro** in `docker-compose.yml`: in produzione usare un secret
  manager (Vault, AWS Secrets Manager, Doppler) e/o `.env` non committato.
- **JWT non revocabili** prima della scadenza: aggiungere una blocklist
  (Redis) per logout immediati o cambio password. Qui sono volutamente assenti
  per non gonfiare la lezione.
- **Refresh token**: non implementati. Il token dura 1h e poi richiede re-login.
  In produzione si separa access (breve) da refresh (lungo, rotato).
- **HTTPS**: in dev tutto su HTTP. In prod, terminare TLS in edge (nginx,
  cloud LB) e impostare `Secure` sul cookie.
- **Rate limiting**: assente. In prod, mettere un rate limiter davanti a
  `/api/auth/login` per mitigare brute-force.
- **CORS**: l'origin è hardcoded a `http://localhost:3000`. In prod,
  parametrizzarla per ambiente.

---

## Licenza

Materiale didattico — uso libero per finalità educative.
