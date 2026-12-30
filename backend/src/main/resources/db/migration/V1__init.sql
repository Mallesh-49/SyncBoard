-- Phase 1 baseline migration
-- Enables pgcrypto for UUID generation in upcoming phases
CREATE EXTENSION IF NOT EXISTS "pgcrypto";
