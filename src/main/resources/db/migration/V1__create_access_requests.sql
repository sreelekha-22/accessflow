CREATE TABLE access_requests (
    id UUID PRIMARY KEY,
    requester_id VARCHAR(200) NOT NULL,
    target_resource VARCHAR(120) NOT NULL,
    requested_access_level VARCHAR(80) NOT NULL,
    business_justification VARCHAR(1000) NOT NULL,
    status VARCHAR(40) NOT NULL,
    reviewed_by VARCHAR(200),
    reviewed_at TIMESTAMP WITH TIME ZONE,
    rejection_reason VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL
);

CREATE INDEX idx_access_requests_requester_created
    ON access_requests (requester_id, created_at DESC);

CREATE INDEX idx_access_requests_status_created
    ON access_requests (status, created_at ASC);
