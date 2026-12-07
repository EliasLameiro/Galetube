ALTER TABLE videos
    ADD COLUMN duration_ms   BIGINT       NULL AFTER size_bytes,
    ADD COLUMN playback_key  VARCHAR(255) NULL AFTER duration_ms,
    ADD COLUMN thumbnail_key VARCHAR(255) NULL AFTER playback_key;