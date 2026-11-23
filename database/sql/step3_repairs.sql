-- Etape 3 : table et contraintes des réparations.
-- Exécuter dans Supabase SQL Editor après l'étape 2.
-- SERIAL / INTEGER sont alignés sur les identifiants créés à l'étape 2.
CREATE TABLE IF NOT EXISTS public.repairs (
    id BIGSERIAL PRIMARY KEY,
    vehicle_id INTEGER NOT NULL REFERENCES public.vehicles(id),
    received_date DATE NOT NULL DEFAULT CURRENT_DATE,
    mileage INTEGER NOT NULL DEFAULT 0 CHECK (mileage >= 0),
    problem TEXT NOT NULL,
    diagnosis TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'RECEPTION'
      CHECK (status IN ('RECEPTION','DIAGNOSTIC','ATTENTE_PIECES','EN_COURS','TERMINEE','LIVREE')),
    delivered_date DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_repairs_vehicle ON public.repairs(vehicle_id);
CREATE INDEX IF NOT EXISTS idx_repairs_status ON public.repairs(status);
CREATE INDEX IF NOT EXISTS idx_repairs_received_date ON public.repairs(received_date DESC);

-- L'accès desktop JDBC utilise le rôle postgres. L'API REST publique reste protégée.
ALTER TABLE public.repairs ENABLE ROW LEVEL SECURITY;
