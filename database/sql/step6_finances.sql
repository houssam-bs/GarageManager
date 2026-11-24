-- GarageManager - Etape 6 : depenses (les revenus viennent des paiements de l'etape 5).
-- A executer UNE FOIS dans Supabase > SQL Editor, apres l'etape 5 (idempotent).

CREATE TABLE IF NOT EXISTS public.expenses (
    id          SERIAL PRIMARY KEY,
    description VARCHAR(150)  NOT NULL,
    category    VARCHAR(20)   NOT NULL CHECK (category IN ('PIECES','CHARGES','SALAIRES','LOYER','OUTILLAGE','AUTRE')),
    amount      NUMERIC(10,2) NOT NULL CHECK (amount > 0),
    spent_at    DATE          NOT NULL DEFAULT CURRENT_DATE,
    created_by  INTEGER       REFERENCES public.app_users(id),
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_expenses_date ON public.expenses (spent_at);

ALTER TABLE public.expenses ENABLE ROW LEVEL SECURITY;
