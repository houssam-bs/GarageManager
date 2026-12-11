-- Schema minimal et isole pour les tests JDBC de ClientDao.
-- Ce script s'execute uniquement dans le conteneur PostgreSQL ephemere Testcontainers.
CREATE TABLE public.garages (
    id BIGINT PRIMARY KEY,
    name VARCHAR(120) NOT NULL
);
INSERT INTO public.garages (id, name) VALUES (1, 'GarageManager Integration Test');

CREATE TABLE public.clients (
    id SERIAL PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    phone VARCHAR(30),
    email VARCHAR(100),
    address VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    garage_id BIGINT NOT NULL DEFAULT 1 REFERENCES public.garages(id)
);

CREATE TABLE public.vehicles (
    id SERIAL PRIMARY KEY,
    client_id INTEGER NOT NULL REFERENCES public.clients(id),
    plate VARCHAR(20) NOT NULL UNIQUE,
    brand VARCHAR(50) NOT NULL,
    model VARCHAR(50) NOT NULL,
    mileage INTEGER NOT NULL DEFAULT 0 CHECK (mileage >= 0),
    notes TEXT,
    garage_id BIGINT NOT NULL DEFAULT 1 REFERENCES public.garages(id)
);

CREATE ROLE garage_test LOGIN PASSWORD 'garage_test_password' NOSUPERUSER NOBYPASSRLS;
GRANT CONNECT ON DATABASE garagemanager_test TO garage_test;
GRANT USAGE ON SCHEMA public TO garage_test;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.clients TO garage_test;
GRANT SELECT ON public.vehicles TO garage_test;
GRANT USAGE, SELECT ON SEQUENCE public.clients_id_seq TO garage_test;
