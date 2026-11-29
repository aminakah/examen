-- Complément SQL reproductible (idempotent) à exécuter APRÈS le premier démarrage en profil tp :
--   psql -U tp_api -d tp_rest -f sql/04_complements.sql
--
-- ddl-auto=update crée les tables et les contraintes déclarées lors de la CRÉATION d'une table,
-- mais ne corrige pas une table déjà existante (contrainte absente, longueur modifiée...).
-- Ce script garantit les contraintes attendues même si les tables existaient auparavant.
\set ON_ERROR_STOP on

DO $$
BEGIN
    -- Unicité de l'email (nom attendu par l'application pour reconnaître le conflit 409)
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uk_app_user_email') THEN
        ALTER TABLE app_user ADD CONSTRAINT uk_app_user_email UNIQUE (email);
    END IF;
    -- Rôle stocké par son libellé
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_app_user_role') THEN
        ALTER TABLE app_user ADD CONSTRAINT ck_app_user_role CHECK (role IN ('USER', 'ADMIN'));
    END IF;
    -- Prix strictement positif
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_product_price_positive') THEN
        ALTER TABLE product ADD CONSTRAINT ck_product_price_positive CHECK (price > 0);
    END IF;
END
$$;
