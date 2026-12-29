CREATE TABLE opportunity_command_receipt (
    tenant_id UUID NOT NULL,
    idempotency_key VARCHAR(256) NOT NULL CHECK (length(trim(idempotency_key)) > 0),
    command_id UUID NOT NULL,
    command_type VARCHAR(180) NOT NULL,
    aggregate_type VARCHAR(120) NOT NULL,
    aggregate_id VARCHAR(180) NOT NULL,
    payload_fingerprint VARCHAR(256) NOT NULL,
    result_type VARCHAR(512) NOT NULL,
    result_payload JSONB NOT NULL,
    completed_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (tenant_id, idempotency_key),
    CONSTRAINT uq_opportunity_command_id UNIQUE (tenant_id, command_id)
);

CREATE TABLE opportunity_audit (
    audit_id UUID NOT NULL,
    command_id UUID NOT NULL,
    tenant_id UUID NOT NULL,
    actor_id UUID NOT NULL,
    aggregate_type VARCHAR(120) NOT NULL,
    aggregate_id VARCHAR(180) NOT NULL,
    action VARCHAR(180) NOT NULL,
    revision_before BIGINT NOT NULL CHECK (revision_before >= 0),
    revision_after BIGINT NOT NULL CHECK (revision_after >= revision_before),
    occurred_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (tenant_id, audit_id),
    CONSTRAINT uq_opportunity_audit_command UNIQUE (tenant_id, command_id)
);
CREATE INDEX ix_opportunity_audit_aggregate
    ON opportunity_audit (tenant_id, aggregate_type, aggregate_id, occurred_at DESC);

CREATE TABLE opportunity_outbox (
    event_id UUID PRIMARY KEY,
    command_id UUID NOT NULL,
    tenant_id UUID NOT NULL,
    aggregate_type VARCHAR(120) NOT NULL,
    aggregate_id VARCHAR(180) NOT NULL,
    event_type VARCHAR(180) NOT NULL,
    schema_version INTEGER NOT NULL CHECK (schema_version > 0),
    payload JSONB NOT NULL,
    correlation_id UUID,
    causation_id UUID,
    occurred_at TIMESTAMPTZ NOT NULL,
    available_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at TIMESTAMPTZ,
    attempts INTEGER NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    last_error TEXT,
    CONSTRAINT uq_opportunity_outbox_command_event UNIQUE (tenant_id, command_id, event_type)
);
CREATE INDEX ix_opportunity_outbox_pending
    ON opportunity_outbox (available_at, occurred_at, event_id) WHERE published_at IS NULL;

DO $$
DECLARE table_name TEXT;
BEGIN
    FOREACH table_name IN ARRAY ARRAY['opportunity_command_receipt','opportunity_audit','opportunity_outbox'] LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', table_name);
        EXECUTE format('ALTER TABLE %I FORCE ROW LEVEL SECURITY', table_name);
        EXECUTE format(
            'CREATE POLICY %I ON %I USING (tenant_id = current_setting(''numou.tenant_id'', true)::uuid) WITH CHECK (tenant_id = current_setting(''numou.tenant_id'', true)::uuid)',
            table_name || '_tenant_policy', table_name);
    END LOOP;
END $$;
