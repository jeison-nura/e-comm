ALTER TABLE identity.refresh_sessions
    DROP CONSTRAINT refresh_sessions_replaced_by_session_id_fkey,
    ADD FOREIGN KEY (replaced_by_session_id)
        REFERENCES identity.refresh_sessions (id) ON DELETE SET NULL;

CREATE INDEX idx_refresh_sessions_expires ON identity.refresh_sessions (expires_at);
CREATE INDEX idx_refresh_sessions_replaced_by ON identity.refresh_sessions (replaced_by_session_id);
