-- Remote UI configuration served by GET /v1/config (strings, feature flags, design tokens).
-- One row per key; the value is any JSON. Edit with SQL, e.g.
--   UPDATE app_config SET value = '{"enabled": false}', updated_at = (EXTRACT(EPOCH FROM NOW()) * 1000)::BIGINT WHERE key = 'map3d';
CREATE TABLE IF NOT EXISTS app_config (
    key        TEXT PRIMARY KEY,
    value      JSONB NOT NULL,
    updated_at BIGINT NOT NULL DEFAULT (EXTRACT(EPOCH FROM NOW()) * 1000)::BIGINT
);

INSERT INTO app_config (key, value) VALUES
    ('map3d', '{"enabled": true}'::jsonb),
    ('strings', '{}'::jsonb)
ON CONFLICT (key) DO NOTHING;
