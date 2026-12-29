CREATE TABLE user_ticket (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    ticket_id BIGINT NOT NULL REFERENCES ticket (id),
    status VARCHAR(20) NOT NULL,
    started_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,
    solution_url TEXT,
    ci_status VARCHAR(20),
    ci_checked_at TIMESTAMPTZ,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_user_ticket_user_id_ticket_id UNIQUE (user_id, ticket_id),
    CONSTRAINT ck_user_ticket_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED')),
    CONSTRAINT ck_user_ticket_ci_status CHECK (ci_status IS NULL OR ci_status IN ('PASSING', 'FAILING', 'UNAVAILABLE')),
    CONSTRAINT ck_user_ticket_in_progress CHECK (
        status <> 'IN_PROGRESS'
        OR (completed_at IS NULL AND solution_url IS NULL AND ci_status IS NULL AND ci_checked_at IS NULL)
    ),
    CONSTRAINT ck_user_ticket_completed CHECK (
        status <> 'COMPLETED'
        OR (completed_at IS NOT NULL AND solution_url IS NOT NULL AND ci_status IS NOT NULL
            AND ci_checked_at IS NOT NULL AND completed_at >= started_at)
    )
);

CREATE INDEX idx_user_ticket_user_id_status ON user_ticket (user_id, status);
