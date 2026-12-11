-- GarageManager - isolation multi-garage (PostgreSQL / Supabase)
-- ATTENTION : migration destructive des donnees de test. Elle vide les tables metier
-- et les comptes existants avant d'activer l'isolation. A executer uniquement apres
-- sauvegarde et validation explicite du proprietaire de la base.
-- Ne jamais executer sur une base contenant des donnees a conserver.

BEGIN;

CREATE TABLE IF NOT EXISTS public.garages (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Le projet est volontairement remis a zero : les comptes de test et leurs donnees
-- ne sont pas migrables automatiquement vers un garage sans choix de proprietaire.
TRUNCATE TABLE public.notifications, public.repair_assignments, public.invoice_parts,
    public.payments, public.invoices, public.repair_parts, public.repairs,
    public.vehicles, public.clients, public.parts, public.expenses, public.app_users, public.garages
    RESTART IDENTITY;

ALTER TABLE public.clients ADD COLUMN IF NOT EXISTS garage_id BIGINT NOT NULL REFERENCES public.garages(id) ON DELETE CASCADE;
ALTER TABLE public.vehicles ADD COLUMN IF NOT EXISTS garage_id BIGINT NOT NULL REFERENCES public.garages(id) ON DELETE CASCADE;
ALTER TABLE public.repairs ADD COLUMN IF NOT EXISTS garage_id BIGINT NOT NULL REFERENCES public.garages(id) ON DELETE CASCADE;
ALTER TABLE public.app_users ADD COLUMN IF NOT EXISTS garage_id BIGINT NOT NULL REFERENCES public.garages(id) ON DELETE CASCADE;
ALTER TABLE public.repair_assignments ADD COLUMN IF NOT EXISTS garage_id BIGINT NOT NULL REFERENCES public.garages(id) ON DELETE CASCADE;
ALTER TABLE public.notifications ADD COLUMN IF NOT EXISTS garage_id BIGINT NOT NULL REFERENCES public.garages(id) ON DELETE CASCADE;
ALTER TABLE public.parts ADD COLUMN IF NOT EXISTS garage_id BIGINT NOT NULL REFERENCES public.garages(id) ON DELETE CASCADE;
ALTER TABLE public.repair_parts ADD COLUMN IF NOT EXISTS garage_id BIGINT NOT NULL REFERENCES public.garages(id) ON DELETE CASCADE;
ALTER TABLE public.invoices ADD COLUMN IF NOT EXISTS garage_id BIGINT NOT NULL REFERENCES public.garages(id) ON DELETE CASCADE;
ALTER TABLE public.invoice_parts ADD COLUMN IF NOT EXISTS garage_id BIGINT NOT NULL REFERENCES public.garages(id) ON DELETE CASCADE;
ALTER TABLE public.payments ADD COLUMN IF NOT EXISTS garage_id BIGINT NOT NULL REFERENCES public.garages(id) ON DELETE CASCADE;
ALTER TABLE public.expenses ADD COLUMN IF NOT EXISTS garage_id BIGINT NOT NULL REFERENCES public.garages(id) ON DELETE CASCADE;

-- Les insertions metier heritent automatiquement du garage de la session JDBC.
DO $$
DECLARE t TEXT;
BEGIN
  FOREACH t IN ARRAY ARRAY['clients','vehicles','repairs','repair_assignments','notifications',
      'parts','repair_parts','invoices','invoice_parts','payments','expenses'] LOOP
    EXECUTE format('ALTER TABLE public.%I ALTER COLUMN garage_id SET DEFAULT NULLIF(current_setting(''app.current_garage_id'', true), '''')::BIGINT', t);
  END LOOP;
END $$;

CREATE INDEX IF NOT EXISTS idx_clients_garage ON public.clients(garage_id);
CREATE INDEX IF NOT EXISTS idx_vehicles_garage ON public.vehicles(garage_id);
CREATE INDEX IF NOT EXISTS idx_repairs_garage_date ON public.repairs(garage_id, received_date DESC, id DESC);
CREATE INDEX IF NOT EXISTS idx_users_garage ON public.app_users(garage_id);
CREATE INDEX IF NOT EXISTS idx_assignments_garage_employee ON public.repair_assignments(garage_id, employee_id);
CREATE INDEX IF NOT EXISTS idx_notifications_garage_recipient ON public.notifications(garage_id, recipient_id, read_at, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_parts_garage_name ON public.parts(garage_id, lower(name));
CREATE INDEX IF NOT EXISTS idx_invoices_garage ON public.invoices(garage_id, repair_id);
CREATE INDEX IF NOT EXISTS idx_payments_garage_date ON public.payments(garage_id, paid_at);
CREATE INDEX IF NOT EXISTS idx_expenses_garage_date ON public.expenses(garage_id, spent_at);

-- Les plaques et references peuvent etre identiques dans deux garages differents.
ALTER TABLE public.vehicles DROP CONSTRAINT IF EXISTS vehicles_plate_key;
CREATE UNIQUE INDEX IF NOT EXISTS ux_vehicles_garage_plate ON public.vehicles(garage_id, plate);
ALTER TABLE public.parts DROP CONSTRAINT IF EXISTS parts_reference_key;
CREATE UNIQUE INDEX IF NOT EXISTS ux_parts_garage_reference ON public.parts(garage_id, reference);

-- Integrite multi-garage : une relation ne peut jamais traverser deux garages.
-- Les index composites sont les cles candidates ciblees par les FK composites.
CREATE UNIQUE INDEX IF NOT EXISTS ux_clients_garage_id_id ON public.clients(garage_id, id);
CREATE UNIQUE INDEX IF NOT EXISTS ux_vehicles_garage_id_id ON public.vehicles(garage_id, id);
CREATE UNIQUE INDEX IF NOT EXISTS ux_repairs_garage_id_id ON public.repairs(garage_id, id);
CREATE UNIQUE INDEX IF NOT EXISTS ux_app_users_garage_id_id ON public.app_users(garage_id, id);
CREATE UNIQUE INDEX IF NOT EXISTS ux_parts_garage_id_id ON public.parts(garage_id, id);
CREATE UNIQUE INDEX IF NOT EXISTS ux_invoices_garage_id_id ON public.invoices(garage_id, id);

-- Suppression/recreation par nom pour rendre ce bloc rejouable.
ALTER TABLE public.vehicles DROP CONSTRAINT IF EXISTS fk_vehicles_garage_client;
ALTER TABLE public.vehicles ADD CONSTRAINT fk_vehicles_garage_client
  FOREIGN KEY (garage_id, client_id) REFERENCES public.clients(garage_id, id);

ALTER TABLE public.repairs DROP CONSTRAINT IF EXISTS fk_repairs_garage_vehicle;
ALTER TABLE public.repairs ADD CONSTRAINT fk_repairs_garage_vehicle
  FOREIGN KEY (garage_id, vehicle_id) REFERENCES public.vehicles(garage_id, id);

ALTER TABLE public.repair_assignments DROP CONSTRAINT IF EXISTS fk_assignments_garage_repair;
ALTER TABLE public.repair_assignments ADD CONSTRAINT fk_assignments_garage_repair
  FOREIGN KEY (garage_id, repair_id) REFERENCES public.repairs(garage_id, id) ON DELETE CASCADE;
ALTER TABLE public.repair_assignments DROP CONSTRAINT IF EXISTS fk_assignments_garage_employee;
ALTER TABLE public.repair_assignments ADD CONSTRAINT fk_assignments_garage_employee
  FOREIGN KEY (garage_id, employee_id) REFERENCES public.app_users(garage_id, id);
ALTER TABLE public.repair_assignments DROP CONSTRAINT IF EXISTS fk_assignments_garage_assigner;
ALTER TABLE public.repair_assignments ADD CONSTRAINT fk_assignments_garage_assigner
  FOREIGN KEY (garage_id, assigned_by) REFERENCES public.app_users(garage_id, id);

ALTER TABLE public.notifications DROP CONSTRAINT IF EXISTS fk_notifications_garage_recipient;
ALTER TABLE public.notifications ADD CONSTRAINT fk_notifications_garage_recipient
  FOREIGN KEY (garage_id, recipient_id) REFERENCES public.app_users(garage_id, id);
ALTER TABLE public.notifications DROP CONSTRAINT IF EXISTS fk_notifications_garage_author;
ALTER TABLE public.notifications ADD CONSTRAINT fk_notifications_garage_author
  FOREIGN KEY (garage_id, author_id) REFERENCES public.app_users(garage_id, id);
ALTER TABLE public.notifications DROP CONSTRAINT IF EXISTS fk_notifications_garage_repair;
ALTER TABLE public.notifications ADD CONSTRAINT fk_notifications_garage_repair
  FOREIGN KEY (garage_id, repair_id) REFERENCES public.repairs(garage_id, id) ON DELETE CASCADE;

ALTER TABLE public.repair_parts DROP CONSTRAINT IF EXISTS fk_repair_parts_garage_repair;
ALTER TABLE public.repair_parts ADD CONSTRAINT fk_repair_parts_garage_repair
  FOREIGN KEY (garage_id, repair_id) REFERENCES public.repairs(garage_id, id) ON DELETE CASCADE;
ALTER TABLE public.repair_parts DROP CONSTRAINT IF EXISTS fk_repair_parts_garage_part;
ALTER TABLE public.repair_parts ADD CONSTRAINT fk_repair_parts_garage_part
  FOREIGN KEY (garage_id, part_id) REFERENCES public.parts(garage_id, id);

ALTER TABLE public.invoices DROP CONSTRAINT IF EXISTS fk_invoices_garage_repair;
ALTER TABLE public.invoices ADD CONSTRAINT fk_invoices_garage_repair
  FOREIGN KEY (garage_id, repair_id) REFERENCES public.repairs(garage_id, id);
ALTER TABLE public.invoices DROP CONSTRAINT IF EXISTS fk_invoices_garage_creator;
ALTER TABLE public.invoices ADD CONSTRAINT fk_invoices_garage_creator
  FOREIGN KEY (garage_id, created_by) REFERENCES public.app_users(garage_id, id);

ALTER TABLE public.invoice_parts DROP CONSTRAINT IF EXISTS fk_invoice_parts_garage_invoice;
ALTER TABLE public.invoice_parts ADD CONSTRAINT fk_invoice_parts_garage_invoice
  FOREIGN KEY (garage_id, invoice_id) REFERENCES public.invoices(garage_id, id) ON DELETE CASCADE;
ALTER TABLE public.invoice_parts DROP CONSTRAINT IF EXISTS fk_invoice_parts_garage_part;
ALTER TABLE public.invoice_parts ADD CONSTRAINT fk_invoice_parts_garage_part
  FOREIGN KEY (garage_id, part_id) REFERENCES public.parts(garage_id, id);

ALTER TABLE public.payments DROP CONSTRAINT IF EXISTS fk_payments_garage_invoice;
ALTER TABLE public.payments ADD CONSTRAINT fk_payments_garage_invoice
  FOREIGN KEY (garage_id, invoice_id) REFERENCES public.invoices(garage_id, id);
ALTER TABLE public.payments DROP CONSTRAINT IF EXISTS fk_payments_garage_creator;
ALTER TABLE public.payments ADD CONSTRAINT fk_payments_garage_creator
  FOREIGN KEY (garage_id, created_by) REFERENCES public.app_users(garage_id, id);

ALTER TABLE public.expenses DROP CONSTRAINT IF EXISTS fk_expenses_garage_creator;
ALTER TABLE public.expenses ADD CONSTRAINT fk_expenses_garage_creator
  FOREIGN KEY (garage_id, created_by) REFERENCES public.app_users(garage_id, id);

-- Les politiques ne servent que si la connexion JDBC n'est ni SUPERUSER ni BYPASSRLS.
DO $$
DECLARE t TEXT;
BEGIN
  FOREACH t IN ARRAY ARRAY['clients','vehicles','repairs','app_users','repair_assignments','notifications',
      'parts','repair_parts','invoices','invoice_parts','payments','expenses'] LOOP
    EXECUTE format('ALTER TABLE public.%I ENABLE ROW LEVEL SECURITY', t);
    EXECUTE format('ALTER TABLE public.%I FORCE ROW LEVEL SECURITY', t);
    EXECUTE format('DROP POLICY IF EXISTS garage_scope ON public.%I', t);
    IF t = 'app_users' THEN
      EXECUTE 'DROP POLICY IF EXISTS app_users_login_select ON public.app_users';
      EXECUTE 'DROP POLICY IF EXISTS app_users_create_owner ON public.app_users';
      EXECUTE 'DROP POLICY IF EXISTS app_users_update_own_garage ON public.app_users';
      EXECUTE 'DROP POLICY IF EXISTS app_users_delete_own_garage ON public.app_users';
    END IF;
  END LOOP;
END $$;

-- Toutes les tables metier : lecture/ecriture dans le garage courant seulement.
DO $$
DECLARE t TEXT;
BEGIN
  FOREACH t IN ARRAY ARRAY['clients','vehicles','repairs','repair_assignments','notifications',
      'parts','repair_parts','invoices','invoice_parts','payments','expenses'] LOOP
    EXECUTE format(
      'CREATE POLICY garage_scope ON public.%I USING (garage_id = NULLIF(current_setting(''app.current_garage_id'', true), '''')::BIGINT) WITH CHECK (garage_id = NULLIF(current_setting(''app.current_garage_id'', true), '''')::BIGINT)', t);
  END LOOP;
END $$;

-- app_users : recherche email autorisee avant connexion, mais aucune modification globale.
CREATE POLICY app_users_login_select ON public.app_users FOR SELECT
  USING (NULLIF(current_setting('app.current_garage_id', true), '') IS NULL
         OR garage_id = NULLIF(current_setting('app.current_garage_id', true), '')::BIGINT);
CREATE POLICY app_users_create_owner ON public.app_users FOR INSERT
  WITH CHECK ((NULLIF(current_setting('app.current_garage_id', true), '') IS NULL AND role = 'RESPONSABLE')
              OR garage_id = NULLIF(current_setting('app.current_garage_id', true), '')::BIGINT);
CREATE POLICY app_users_update_own_garage ON public.app_users FOR UPDATE
  USING (garage_id = NULLIF(current_setting('app.current_garage_id', true), '')::BIGINT)
  WITH CHECK (garage_id = NULLIF(current_setting('app.current_garage_id', true), '')::BIGINT);
CREATE POLICY app_users_delete_own_garage ON public.app_users FOR DELETE
  USING (garage_id = NULLIF(current_setting('app.current_garage_id', true), '')::BIGINT);

ALTER TABLE public.garages ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.garages FORCE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS garage_scope ON public.garages;
DROP POLICY IF EXISTS garages_login_select ON public.garages;
DROP POLICY IF EXISTS garages_create ON public.garages;
DROP POLICY IF EXISTS garages_update_own ON public.garages;
DROP POLICY IF EXISTS garages_delete_own ON public.garages;
CREATE POLICY garages_login_select ON public.garages FOR SELECT
  USING (NULLIF(current_setting('app.current_garage_id', true), '') IS NULL
         OR id = NULLIF(current_setting('app.current_garage_id', true), '')::BIGINT);
CREATE POLICY garages_create ON public.garages FOR INSERT WITH CHECK (true);
CREATE POLICY garages_update_own ON public.garages FOR UPDATE
  USING (id = NULLIF(current_setting('app.current_garage_id', true), '')::BIGINT)
  WITH CHECK (id = NULLIF(current_setting('app.current_garage_id', true), '')::BIGINT);
CREATE POLICY garages_delete_own ON public.garages FOR DELETE
  USING (id = NULLIF(current_setting('app.current_garage_id', true), '')::BIGINT);

COMMIT;

-- Ensuite, executer step7b_app_role.sql, remplacer db.user par garage_app dans db.properties
-- et definir le mot de passe de ce role. Ne pas utiliser postgres/service_role dans l'application.
