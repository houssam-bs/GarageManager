-- GarageManager - Etape 4 : pieces de rechange et pieces utilisees dans une reparation.
-- A executer UNE FOIS dans Supabase > SQL Editor, apres l'etape 3 (idempotent).
-- repairs.id est un BIGSERIAL (etape 3) : repair_parts.repair_id est donc BIGINT.

CREATE TABLE IF NOT EXISTS public.parts (
    id            SERIAL PRIMARY KEY,
    reference     VARCHAR(30)   NOT NULL UNIQUE,
    name          VARCHAR(100)  NOT NULL,
    category      VARCHAR(50),
    price         NUMERIC(10,2) NOT NULL DEFAULT 0 CHECK (price >= 0),
    quantity      INTEGER       NOT NULL DEFAULT 0 CHECK (quantity >= 0),   -- jamais negatif
    min_threshold INTEGER       NOT NULL DEFAULT 0 CHECK (min_threshold >= 0),
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_parts_name     ON public.parts (lower(name));
CREATE INDEX IF NOT EXISTS idx_parts_category ON public.parts (category);

-- Une ligne = une piece utilisee dans une reparation. Le prix est fige au moment de l'ajout
-- (une hausse de tarif ne modifie pas les reparations deja faites ni les futures factures).
CREATE TABLE IF NOT EXISTS public.repair_parts (
    id         SERIAL PRIMARY KEY,
    repair_id  BIGINT        NOT NULL REFERENCES public.repairs(id) ON DELETE CASCADE,
    part_id    INTEGER       NOT NULL REFERENCES public.parts(id),
    quantity   INTEGER       NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(10,2) NOT NULL CHECK (unit_price >= 0),
    UNIQUE (repair_id, part_id)
);
CREATE INDEX IF NOT EXISTS idx_repair_parts_repair ON public.repair_parts (repair_id);

ALTER TABLE public.parts        ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.repair_parts ENABLE ROW LEVEL SECURITY;
