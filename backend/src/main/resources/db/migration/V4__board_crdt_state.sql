-- Phase 6: Yjs CRDT Binary State Persistence for Recovery & Auto-Save

CREATE TABLE board_crdt_states (
    board_id UUID PRIMARY KEY REFERENCES boards (id) ON DELETE CASCADE,
    yjs_state BYTEA NOT NULL,
    updated_by UUID REFERENCES users (id),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
