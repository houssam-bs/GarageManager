-- Executer avec un role administrateur Supabase, apres step7_multi_garage.sql.
-- Le role est cree SANS mot de passe afin d'eviter de laisser le mot de passe exemple
-- REPLACE_WITH_A_STRONG_PASSWORD actif par oubli.
DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'garage_app') THEN
    CREATE ROLE garage_app LOGIN NOSUPERUSER NOBYPASSRLS;
  END IF;
END $$;

ALTER ROLE garage_app LOGIN NOSUPERUSER NOBYPASSRLS;
GRANT CONNECT ON DATABASE postgres TO garage_app;
GRANT USAGE ON SCHEMA public TO garage_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO garage_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO garage_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA public
  GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO garage_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA public
  GRANT USAGE, SELECT ON SEQUENCES TO garage_app;

-- ETAPE OBLIGATOIRE : definir un mot de passe fort dans SQL Editor, puis le stocker
-- uniquement dans src/main/resources/db.properties (fichier ignore par Git).
-- ALTER ROLE garage_app WITH PASSWORD 'REMPLACER_PAR_UN_SECRET_LONG_ET_UNIQUE';
