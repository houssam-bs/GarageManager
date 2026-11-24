-- GarageManager - Etape 5 : factures et paiements.
-- A executer UNE FOIS dans Supabase > SQL Editor, apres les etapes 3, 4 et 4b (idempotent).
-- repairs.id est BIGINT : repair_id l'est aussi.

CREATE SEQUENCE IF NOT EXISTS public.invoice_number_seq;

-- Une facture par reparation. Total = main-d'oeuvre + pieces (calcule, jamais stocke).
CREATE TABLE IF NOT EXISTS public.invoices (
    id                 SERIAL PRIMARY KEY,
    number             VARCHAR(20)   NOT NULL UNIQUE,                  -- ex. F-2026-0001
    repair_id          BIGINT        NOT NULL UNIQUE REFERENCES public.repairs(id),
    invoice_date       DATE          NOT NULL DEFAULT CURRENT_DATE,
    labour_amount      NUMERIC(10,2) NOT NULL DEFAULT 0 CHECK (labour_amount >= 0),
    labour_description VARCHAR(200),
    created_by         INTEGER       REFERENCES public.app_users(id),
    created_at         TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

-- Pieces facturees : copie figee des pieces utilisees au moment de la facture.
CREATE TABLE IF NOT EXISTS public.invoice_parts (
    id         SERIAL PRIMARY KEY,
    invoice_id INTEGER       NOT NULL REFERENCES public.invoices(id) ON DELETE CASCADE,
    part_id    INTEGER       REFERENCES public.parts(id),
    reference  VARCHAR(30)   NOT NULL,
    name       VARCHAR(100)  NOT NULL,
    quantity   INTEGER       NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(10,2) NOT NULL CHECK (unit_price >= 0)
);
CREATE INDEX IF NOT EXISTS idx_invoice_parts_invoice ON public.invoice_parts (invoice_id);

-- Paiements (totaux ou partiels). Cette table est la SOURCE des revenus (etape 6) :
-- un paiement n'est jamais saisi une 2e fois comme "revenu".
CREATE TABLE IF NOT EXISTS public.payments (
    id         SERIAL PRIMARY KEY,
    invoice_id INTEGER       NOT NULL REFERENCES public.invoices(id),
    amount     NUMERIC(10,2) NOT NULL CHECK (amount > 0),
    method     VARCHAR(20)   NOT NULL CHECK (method IN ('ESPECES','CARTE','VIREMENT','CHEQUE')),
    paid_at    DATE          NOT NULL DEFAULT CURRENT_DATE,
    created_by INTEGER       REFERENCES public.app_users(id),
    created_at TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_payments_invoice ON public.payments (invoice_id);
CREATE INDEX IF NOT EXISTS idx_payments_date    ON public.payments (paid_at);

ALTER TABLE public.invoices      ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.invoice_parts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.payments      ENABLE ROW LEVEL SECURITY;
