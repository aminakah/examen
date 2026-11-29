-- À exécuter UNE fois avec un compte d'administration PostgreSQL (ex. postgres) :
--   psql -U postgres -d postgres -f sql/01_create_role.sql
-- Le mot de passe n'est PAS écrit dans ce fichier : il est saisi ensuite de façon interactive
--   psql -U postgres -d postgres -c '\password tp_api'
--
-- tp_api : rôle de connexion, ni superutilisateur, ni créateur de bases ou de rôles.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'tp_api') THEN
        CREATE ROLE tp_api LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS;
    END IF;
END
$$;

-- Vérification des attributs du rôle
SELECT rolname, rolcanlogin, rolsuper, rolcreatedb, rolcreaterole
FROM pg_roles WHERE rolname = 'tp_api';
