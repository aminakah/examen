\set ON_ERROR_STOP on

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uk_app_user_email') THEN
        ALTER TABLE app_user ADD CONSTRAINT uk_app_user_email UNIQUE (email);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_app_user_role') THEN
        ALTER TABLE app_user ADD CONSTRAINT ck_app_user_role CHECK (role IN ('USER', 'ADMIN'));
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_product_price_positive') THEN
        ALTER TABLE product ADD CONSTRAINT ck_product_price_positive CHECK (price > 0);
    END IF;
END
$$;
