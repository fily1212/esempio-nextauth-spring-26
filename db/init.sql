-- DevNotes — schema iniziale e seed didattico
--
-- PERCHÉ separare 'roles' in tabella e usare una join table 'user_roles':
-- Modellare il ruolo come stringa nella tabella users sembrerebbe più semplice,
-- ma renderebbe rigido il sistema (es. impossibile assegnare più ruoli, hardcoded
-- nel codice). Una tabella roles + join table user_roles è la forma canonica
-- RBAC: estendibile, normalizzata, allineata a Spring Security che si aspetta
-- una collezione di GrantedAuthority.

-- Estensione per UUID se ci servisse: qui usiamo BIGSERIAL per semplicità.

CREATE TABLE roles (
    id          BIGSERIAL PRIMARY KEY,
    -- Convenzione Spring Security: i nomi dei ruoli iniziano con "ROLE_".
    -- @PreAuthorize("hasRole('ADMIN')") cerca esattamente "ROLE_ADMIN" tra
    -- le authorities. Memorizzare già col prefisso evita conversioni a runtime.
    name        VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(255) NOT NULL UNIQUE,
    -- La password è memorizzata SOLO come hash bcrypt. Non si salva mai
    -- in chiaro né con hash veloci (MD5/SHA1): bcrypt è progettato per
    -- essere lento, mitigando attacchi brute-force/rainbow-table.
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(255),
    enabled         BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Join table N:N tra users e roles. Composta da entrambe le PK come PK
-- composta per impedire duplicati (un utente non può avere lo stesso ruolo
-- due volte) ed evitare una colonna id surrogata inutile.
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES roles(id) ON DELETE RESTRICT,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE notes (
    id          BIGSERIAL PRIMARY KEY,
    -- ON DELETE CASCADE: cancellando l'utente, le sue note vengono rimosse.
    -- Coerente con GDPR (right to be forgotten) e con l'integrità referenziale.
    user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title       VARCHAR(255) NOT NULL,
    content     TEXT NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Indice sull'FK più letta: GET /api/notes filtra "WHERE user_id = ?".
-- Senza indice il piano diventa Seq Scan e degrada con la crescita delle note.
CREATE INDEX idx_notes_user_id ON notes(user_id);

-- ============================================================================
-- SEED DIDATTICO
-- ============================================================================
-- Le password sono bcrypt-hashed (cost=10) della stringa "password123".
-- Per generarne altri hash: https://bcrypt-generator.com/ oppure il comando
-- in qualsiasi shell con htpasswd / Spring BCryptPasswordEncoder.
-- Hash stabile fornito qui per semplicità del setup didattico.

INSERT INTO roles (name) VALUES
    ('ROLE_USER'),
    ('ROLE_ADMIN');

-- Hash bcrypt di "password123"
-- $2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy
INSERT INTO users (email, password_hash, full_name) VALUES
    ('admin@devnotes.com', '$2y$10$09hBXjyABF7Nvc52kKpn/ej2qqCFqKPIpfznbBIWS9Y/H8GmaTxmC', 'Alice Admin'),
    ('user@devnotes.com',  '$2y$10$09hBXjyABF7Nvc52kKpn/ej2qqCFqKPIpfznbBIWS9Y/H8GmaTxmC', 'Bob User');

-- Mappatura ruoli: admin ottiene ENTRAMBI i ruoli (un admin è anche utente).
-- Questo riflette il principio "un admin ha tutte le capability di un user".
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u, roles r
WHERE (u.email = 'admin@devnotes.com' AND r.name IN ('ROLE_ADMIN', 'ROLE_USER'))
   OR (u.email = 'user@devnotes.com'  AND r.name = 'ROLE_USER');

INSERT INTO notes (user_id, title, content)
SELECT id, 'Benvenuto in DevNotes', 'Questa è la tua prima nota. Provane a creare una nuova!'
FROM users WHERE email = 'user@devnotes.com';

INSERT INTO notes (user_id, title, content)
SELECT id, 'Lista della spesa', 'Latte, pane, uova.'
FROM users WHERE email = 'user@devnotes.com';

INSERT INTO notes (user_id, title, content)
SELECT id, 'Note di sistema', 'Memo riservato all''admin: ricorda di rivedere i log settimanali.'
FROM users WHERE email = 'admin@devnotes.com';
