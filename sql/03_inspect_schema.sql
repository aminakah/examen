-- Inspection du schéma créé par Hibernate (ddl-auto=update) :
--   psql -U tp_api -d tp_rest -f sql/03_inspect_schema.sql
\d app_user
\d product

SELECT conrelid::regclass AS table_name, conname, pg_get_constraintdef(oid) AS definition
FROM pg_constraint
WHERE conrelid IN ('app_user'::regclass, 'product'::regclass)
ORDER BY 1, 2;
