ALTER TABLE users DROP COLUMN cpf_hash;

ALTER TABLE users ADD COLUMN username VARCHAR(30) NOT NULL;
ALTER TABLE users ADD COLUMN mobile_hash VARCHAR(64);
ALTER TABLE users ALTER COLUMN email_hash DROP NOT NULL;

ALTER TABLE users ADD CONSTRAINT uq_users_username UNIQUE (username);
ALTER TABLE users ADD CONSTRAINT uq_users_mobile_hash UNIQUE (mobile_hash);
ALTER TABLE users ADD CONSTRAINT users_contact_check
    CHECK (email_hash IS NOT NULL OR mobile_hash IS NOT NULL);
