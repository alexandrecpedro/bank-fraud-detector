ALTER TABLE api_user RENAME TO users;

ALTER TABLE users RENAME CONSTRAINT api_user_pkey TO users_pkey;
ALTER TABLE users RENAME CONSTRAINT api_user_role_check TO users_role_check;
ALTER TABLE users RENAME CONSTRAINT uq_api_user_email_hash TO uq_users_email_hash;
ALTER TABLE users RENAME CONSTRAINT uq_api_user_cpf_hash TO uq_users_cpf_hash;
ALTER TABLE users RENAME CONSTRAINT fk_api_user_created_by TO fk_users_created_by;
