-- GarageManager - Mise a jour du cahier des charges (novembre 2026)
-- Comptes utilisateurs geres par l'application, affectation des employes, notifications.
-- A executer UNE FOIS dans Supabase > SQL Editor, apres step3 et step4 (idempotent).

-- 1) Comptes : mots de passe haches (BCrypt), jamais en clair.
--    Le Responsable cree le compte ; un code temporaire (haché aussi) permet a l'employe de definir son mot de passe.
CREATE TABLE IF NOT EXISTS public.app_users (
    id                SERIAL PRIMARY KEY,
    full_name         VARCHAR(100) NOT NULL,
    email             VARCHAR(150) NOT NULL,
    role              VARCHAR(20)  NOT NULL CHECK (role IN ('RESPONSABLE','EMPLOYE')),
    password_hash     VARCHAR(100),                       -- NULL tant que le mot de passe n'est pas defini
    active            BOOLEAN      NOT NULL DEFAULT TRUE, -- desactiver = bloquer la connexion, sans supprimer l'historique
    must_set_password BOOLEAN      NOT NULL DEFAULT TRUE,
    temp_code_hash    VARCHAR(100),                       -- code temporaire hache, usage unique
    temp_code_expires TIMESTAMPTZ,                        -- et limite dans le temps
    failed_attempts   INTEGER      NOT NULL DEFAULT 0,
    locked_until      TIMESTAMPTZ,
    last_login        TIMESTAMPTZ,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE UNIQUE INDEX IF NOT EXISTS ux_app_users_email ON public.app_users (lower(email));

-- 2) Affectation d'une reparation a un ou plusieurs employes (chaque affectation est enregistree).
CREATE TABLE IF NOT EXISTS public.repair_assignments (
    id          SERIAL PRIMARY KEY,
    repair_id   BIGINT      NOT NULL REFERENCES public.repairs(id) ON DELETE CASCADE,
    employee_id INTEGER     NOT NULL REFERENCES public.app_users(id),
    assigned_by INTEGER     NOT NULL REFERENCES public.app_users(id),
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (repair_id, employee_id)
);
CREATE INDEX IF NOT EXISTS idx_assignments_employee ON public.repair_assignments (employee_id);

-- 3) Notifications : auteur, date, type de changement, etat de lecture.
CREATE TABLE IF NOT EXISTS public.notifications (
    id           BIGSERIAL PRIMARY KEY,
    recipient_id INTEGER     NOT NULL REFERENCES public.app_users(id),
    author_id    INTEGER     NOT NULL REFERENCES public.app_users(id),
    repair_id    BIGINT      NOT NULL REFERENCES public.repairs(id) ON DELETE CASCADE,
    type         VARCHAR(30) NOT NULL CHECK (type IN ('ASSIGNMENT','STATUS_CHANGE','DIAGNOSIS_CHANGE')),
    message      TEXT        NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    read_at      TIMESTAMPTZ                              -- NULL = non lue
);
CREATE INDEX IF NOT EXISTS idx_notifications_recipient ON public.notifications (recipient_id, read_at, created_at DESC);

ALTER TABLE public.app_users           ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.repair_assignments  ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.notifications       ENABLE ROW LEVEL SECURITY;
