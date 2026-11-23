-- GarageManager - schema PostgreSQL COMPLET (version novembre 2026)
-- Ce fichier represente l'etat final de la base pour une NOUVELLE installation.
-- Il est execute MANUELLEMENT depuis Supabase SQL Editor (ou psql).
-- L'application Java ne lance pas ce fichier au demarrage.
-- Pour une base deja existante, utiliser les scripts d'etapes adaptes a son etat
-- et ne pas relancer ce schema complet comme une migration.

BEGIN;

-- 1. Clients et vehicules
CREATE TABLE IF NOT EXISTS public.clients (
    id         SERIAL PRIMARY KEY,
    full_name  VARCHAR(100) NOT NULL,
    phone      VARCHAR(30),
    email      VARCHAR(100),
    address    VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.vehicles (
    id         SERIAL PRIMARY KEY,
    client_id  INTEGER NOT NULL REFERENCES public.clients(id),
    plate      VARCHAR(20) NOT NULL UNIQUE,
    brand      VARCHAR(50) NOT NULL,
    model      VARCHAR(50) NOT NULL,
    mileage    INTEGER NOT NULL DEFAULT 0 CHECK (mileage >= 0),
    notes      TEXT
);

-- 2. Reparations (BIGSERIAL : repair_id est BIGINT dans les tables dependantes)
CREATE TABLE IF NOT EXISTS public.repairs (
    id            BIGSERIAL PRIMARY KEY,
    vehicle_id    INTEGER NOT NULL REFERENCES public.vehicles(id),
    received_date DATE NOT NULL DEFAULT CURRENT_DATE,
    mileage       INTEGER NOT NULL DEFAULT 0 CHECK (mileage >= 0),
    problem       TEXT NOT NULL,
    diagnosis     TEXT,
    status        VARCHAR(30) NOT NULL DEFAULT 'RECEPTION'
                  CHECK (status IN ('RECEPTION','DIAGNOSTIC','ATTENTE_PIECES','EN_COURS','TERMINEE','LIVREE')),
    delivered_date DATE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3. Comptes applicatifs, affectations et notifications
-- Les mots de passe et codes temporaires sont stockes sous forme de hash BCrypt.
CREATE TABLE IF NOT EXISTS public.app_users (
    id                SERIAL PRIMARY KEY,
    full_name         VARCHAR(100) NOT NULL,
    email             VARCHAR(150) NOT NULL,
    role              VARCHAR(20) NOT NULL CHECK (role IN ('RESPONSABLE','EMPLOYE')),
    password_hash     VARCHAR(100),
    active            BOOLEAN NOT NULL DEFAULT TRUE,
    must_set_password BOOLEAN NOT NULL DEFAULT TRUE,
    temp_code_hash    VARCHAR(100),
    temp_code_expires TIMESTAMPTZ,
    failed_attempts  INTEGER NOT NULL DEFAULT 0,
    locked_until      TIMESTAMPTZ,
    last_login        TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.repair_assignments (
    id          SERIAL PRIMARY KEY,
    repair_id   BIGINT NOT NULL REFERENCES public.repairs(id) ON DELETE CASCADE,
    employee_id INTEGER NOT NULL REFERENCES public.app_users(id),
    assigned_by INTEGER NOT NULL REFERENCES public.app_users(id),
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (repair_id, employee_id)
);

CREATE TABLE IF NOT EXISTS public.notifications (
    id           BIGSERIAL PRIMARY KEY,
    recipient_id INTEGER NOT NULL REFERENCES public.app_users(id),
    author_id    INTEGER NOT NULL REFERENCES public.app_users(id),
    repair_id    BIGINT NOT NULL REFERENCES public.repairs(id) ON DELETE CASCADE,
    type         VARCHAR(30) NOT NULL CHECK (type IN ('ASSIGNMENT','STATUS_CHANGE','DIAGNOSIS_CHANGE')),
    message      TEXT NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    read_at      TIMESTAMPTZ
);

-- 4. Pieces et pieces utilisees dans les reparations
CREATE TABLE IF NOT EXISTS public.parts (
    id            SERIAL PRIMARY KEY,
    reference     VARCHAR(30) NOT NULL UNIQUE,
    name          VARCHAR(100) NOT NULL,
    category      VARCHAR(50),
    price         NUMERIC(10,2) NOT NULL DEFAULT 0 CHECK (price >= 0),
    quantity      INTEGER NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    min_threshold INTEGER NOT NULL DEFAULT 0 CHECK (min_threshold >= 0),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.repair_parts (
    id         SERIAL PRIMARY KEY,
    repair_id  BIGINT NOT NULL REFERENCES public.repairs(id) ON DELETE CASCADE,
    part_id    INTEGER NOT NULL REFERENCES public.parts(id),
    quantity   INTEGER NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(10,2) NOT NULL CHECK (unit_price >= 0),
    UNIQUE (repair_id, part_id)
);

-- 5. Factures, copies figees des pieces et paiements
CREATE SEQUENCE IF NOT EXISTS public.invoice_number_seq;

CREATE TABLE IF NOT EXISTS public.invoices (
    id                 SERIAL PRIMARY KEY,
    number             VARCHAR(20) NOT NULL UNIQUE,
    repair_id          BIGINT NOT NULL UNIQUE REFERENCES public.repairs(id),
    invoice_date       DATE NOT NULL DEFAULT CURRENT_DATE,
    labour_amount      NUMERIC(10,2) NOT NULL DEFAULT 0 CHECK (labour_amount >= 0),
    labour_description VARCHAR(200),
    created_by         INTEGER REFERENCES public.app_users(id),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.invoice_parts (
    id         SERIAL PRIMARY KEY,
    invoice_id INTEGER NOT NULL REFERENCES public.invoices(id) ON DELETE CASCADE,
    part_id    INTEGER REFERENCES public.parts(id),
    reference  VARCHAR(30) NOT NULL,
    name       VARCHAR(100) NOT NULL,
    quantity   INTEGER NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(10,2) NOT NULL CHECK (unit_price >= 0)
);

CREATE TABLE IF NOT EXISTS public.payments (
    id         SERIAL PRIMARY KEY,
    invoice_id INTEGER NOT NULL REFERENCES public.invoices(id),
    amount     NUMERIC(10,2) NOT NULL CHECK (amount > 0),
    method     VARCHAR(20) NOT NULL CHECK (method IN ('ESPECES','CARTE','VIREMENT','CHEQUE')),
    paid_at    DATE NOT NULL DEFAULT CURRENT_DATE,
    created_by INTEGER REFERENCES public.app_users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 6. Depenses (les revenus sont calcules a partir des paiements)
CREATE TABLE IF NOT EXISTS public.expenses (
    id          SERIAL PRIMARY KEY,
    description VARCHAR(150) NOT NULL,
    category    VARCHAR(20) NOT NULL CHECK (category IN ('PIECES','CHARGES','SALAIRES','LOYER','OUTILLAGE','AUTRE')),
    amount      NUMERIC(10,2) NOT NULL CHECK (amount > 0),
    spent_at    DATE NOT NULL DEFAULT CURRENT_DATE,
    created_by  INTEGER REFERENCES public.app_users(id),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Index utilises par les recherches, filtres et historiques de l'application.
CREATE INDEX IF NOT EXISTS idx_clients_name ON public.clients (lower(full_name));
CREATE INDEX IF NOT EXISTS idx_vehicles_client ON public.vehicles (client_id);
CREATE INDEX IF NOT EXISTS idx_repairs_vehicle ON public.repairs (vehicle_id);
CREATE INDEX IF NOT EXISTS idx_repairs_status ON public.repairs (status);
CREATE INDEX IF NOT EXISTS idx_repairs_received_date ON public.repairs (received_date DESC);
CREATE UNIQUE INDEX IF NOT EXISTS ux_app_users_email ON public.app_users (lower(email));
CREATE INDEX IF NOT EXISTS idx_assignments_employee ON public.repair_assignments (employee_id);
CREATE INDEX IF NOT EXISTS idx_notifications_recipient ON public.notifications (recipient_id, read_at, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_parts_name ON public.parts (lower(name));
CREATE INDEX IF NOT EXISTS idx_parts_category ON public.parts (category);
CREATE INDEX IF NOT EXISTS idx_repair_parts_repair ON public.repair_parts (repair_id);
CREATE INDEX IF NOT EXISTS idx_invoice_parts_invoice ON public.invoice_parts (invoice_id);
CREATE INDEX IF NOT EXISTS idx_payments_invoice ON public.payments (invoice_id);
CREATE INDEX IF NOT EXISTS idx_payments_date ON public.payments (paid_at);
CREATE INDEX IF NOT EXISTS idx_expenses_date ON public.expenses (spent_at);

-- Protection de l'API REST Supabase. La connexion JDBC de l'application
-- utilise le role PostgreSQL configure dans db.properties.
ALTER TABLE public.clients ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.vehicles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.repairs ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.app_users ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.repair_assignments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.notifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.parts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.repair_parts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.invoices ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.invoice_parts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.payments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.expenses ENABLE ROW LEVEL SECURITY;

COMMIT;
