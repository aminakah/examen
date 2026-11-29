-- À exécuter avec un compte d'administration, une fois par base :
--   psql -U postgres -d postgres -v db_name=tp_rest      -f sql/02_create_database.sql   (démonstration)
--   psql -U postgres -d postgres -v db_name=tp_rest_test -f sql/02_create_database.sql   (tests d'intégration)
--
-- La base appartient à tp_api, qui devient aussi propriétaire du schéma public :
-- il peut y créer et utiliser ses tables, sans aucun droit global supplémentaire.
\set ON_ERROR_STOP on

SELECT format('CREATE DATABASE %I OWNER tp_api ENCODING ''UTF8'' TEMPLATE template0', :'db_name')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = :'db_name')
\gexec

\connect :"db_name"

-- Schéma public : propriété de tp_api ; personne d'autre ne peut y créer d'objets
ALTER SCHEMA public OWNER TO tp_api;
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
GRANT USAGE, CREATE ON SCHEMA public TO tp_api;
REVOKE ALL ON DATABASE :"db_name" FROM PUBLIC;
GRANT CONNECT, TEMPORARY ON DATABASE :"db_name" TO tp_api;

-- Vérification
SELECT current_database() AS base, pg_get_userbyid(d.datdba) AS proprietaire_base,
       n.nspowner::regrole AS proprietaire_schema_public
FROM pg_database d, pg_namespace n
WHERE d.datname = current_database() AND n.nspname = 'public';
