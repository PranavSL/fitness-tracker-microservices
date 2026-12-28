-- Keycloak owns credentials. This column held plain-text or dummy passwords.
-- IF EXISTS keeps this safe on a fresh database, where Hibernate creates the table afterwards.
ALTER TABLE IF EXISTS users DROP COLUMN IF EXISTS password;
