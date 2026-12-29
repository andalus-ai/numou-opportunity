CREATE TABLE opportunity_aggregate (
    tenant_id UUID NOT NULL,
    aggregate_id UUID NOT NULL,
    revision BIGINT NOT NULL CHECK (revision >= 0),
    payload_schema_version INTEGER NOT NULL CHECK (payload_schema_version > 0),
    payload JSONB NOT NULL CHECK (jsonb_typeof(payload) = 'object'),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (tenant_id, aggregate_id)
);

CREATE TABLE opportunity_expression_of_interest (
    tenant_id UUID NOT NULL,
    aggregate_id UUID NOT NULL,
    revision BIGINT NOT NULL CHECK (revision >= 0),
    payload_schema_version INTEGER NOT NULL CHECK (payload_schema_version > 0),
    payload JSONB NOT NULL CHECK (jsonb_typeof(payload) = 'object'),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (tenant_id, aggregate_id)
);

CREATE TABLE opportunity_application (
    tenant_id UUID NOT NULL,
    aggregate_id UUID NOT NULL,
    revision BIGINT NOT NULL CHECK (revision >= 0),
    payload_schema_version INTEGER NOT NULL CHECK (payload_schema_version > 0),
    payload JSONB NOT NULL CHECK (jsonb_typeof(payload) = 'object'),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (tenant_id, aggregate_id)
);

CREATE TABLE opportunity_invitation (
    tenant_id UUID NOT NULL,
    aggregate_id UUID NOT NULL,
    revision BIGINT NOT NULL CHECK (revision >= 0),
    payload_schema_version INTEGER NOT NULL CHECK (payload_schema_version > 0),
    payload JSONB NOT NULL CHECK (jsonb_typeof(payload) = 'object'),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (tenant_id, aggregate_id)
);

CREATE TABLE opportunity_eligibility_evaluation (
    tenant_id UUID NOT NULL,
    aggregate_id UUID NOT NULL,
    revision BIGINT NOT NULL CHECK (revision >= 0),
    payload_schema_version INTEGER NOT NULL CHECK (payload_schema_version > 0),
    payload JSONB NOT NULL CHECK (jsonb_typeof(payload) = 'object'),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (tenant_id, aggregate_id)
);

DO $$
DECLARE table_name TEXT;
BEGIN
    FOREACH table_name IN ARRAY ARRAY[
        'opportunity_aggregate',
        'opportunity_expression_of_interest',
        'opportunity_application',
        'opportunity_invitation',
        'opportunity_eligibility_evaluation'
    ] LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', table_name);
        EXECUTE format('ALTER TABLE %I FORCE ROW LEVEL SECURITY', table_name);
        EXECUTE format(
            'CREATE POLICY %I ON %I USING (tenant_id = current_setting(''numou.tenant_id'', true)::uuid) WITH CHECK (tenant_id = current_setting(''numou.tenant_id'', true)::uuid)',
            table_name || '_tenant_policy', table_name);
    END LOOP;
END $$;
