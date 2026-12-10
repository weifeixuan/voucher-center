ALTER TABLE vch_template
    ADD published_template_code VARCHAR(32)
        GENERATED ALWAYS AS (
            CASE WHEN status = 'PUBLISHED' THEN template_code ELSE NULL END
        ) STORED;

ALTER TABLE vch_template
    ADD UNIQUE KEY uk_tenant_published_template (tenant_id, published_template_code);
