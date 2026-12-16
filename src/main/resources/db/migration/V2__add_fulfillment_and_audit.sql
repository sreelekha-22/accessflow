ALTER TABLE access_requests
    ADD COLUMN IF NOT EXISTS fulfilled_by VARCHAR(200);

ALTER TABLE access_requests
    ADD COLUMN IF NOT EXISTS fulfilled_at TIMESTAMP WITH TIME ZONE;

CREATE TABLE IF NOT EXISTS access_request_audit (
    id UUID PRIMARY KEY,
    request_id UUID NOT NULL,
    action VARCHAR(40) NOT NULL,
    previous_status VARCHAR(40),
    new_status VARCHAR(40) NOT NULL,
    actor_id VARCHAR(200) NOT NULL,
    actor_role VARCHAR(40) NOT NULL,
    reason VARCHAR(500),
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_access_request_audit_request_time
    ON access_request_audit (request_id, occurred_at ASC);
