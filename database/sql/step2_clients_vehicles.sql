-- GarageManager - Etape 2 : tables Clients et Vehicules
-- A executer UNE FOIS dans Supabase > SQL Editor (idempotent : sans danger si deja cree).
-- L'application ne cree plus de tables au demarrage.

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
    client_id  INT NOT NULL REFERENCES public.clients(id),
    plate      VARCHAR(20) NOT NULL UNIQUE,
    brand      VARCHAR(50) NOT NULL,
    model      VARCHAR(50) NOT NULL,
    mileage    INT NOT NULL DEFAULT 0 CHECK (mileage >= 0),
    notes      TEXT
);

CREATE INDEX IF NOT EXISTS idx_clients_name    ON public.clients (lower(full_name));
CREATE INDEX IF NOT EXISTS idx_vehicles_client ON public.vehicles (client_id);

-- Securite : l'API REST publique de Supabase (cle publishable) ne doit pas
-- pouvoir lire/ecrire ces tables. RLS active SANS policy = acces REST refuse.
-- L'appli desktop passe par JDBC avec le role postgres (qui contourne RLS) : elle continue de fonctionner.
ALTER TABLE public.clients  ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.vehicles ENABLE ROW LEVEL SECURITY;
