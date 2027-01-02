-- Phase 8: Board Snapshots & Version History

CREATE TABLE board_snapshots (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    board_id UUID NOT NULL REFERENCES boards (id) ON DELETE CASCADE,
    version BIGINT NOT NULL,
    label VARCHAR(150) NOT NULL,
    elements_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    yjs_state BYTEA,
    created_by UUID NOT NULL REFERENCES users (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_board_snapshots_board_created ON board_snapshots (board_id, created_at DESC);
