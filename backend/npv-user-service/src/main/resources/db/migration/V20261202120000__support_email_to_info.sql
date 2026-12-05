-- Board direction 2026-12-02: point support mail at the platform mailbox.
-- support_email stays admin-configurable. Only the seeded support@pario.ng value
-- is moved, so a destination an admin has deliberately set is left alone.
INSERT INTO platform_settings (setting_key, setting_value) VALUES ('support_email', 'info@pario.ng')
ON DUPLICATE KEY UPDATE setting_value = IF(setting_value = 'support@pario.ng', 'info@pario.ng', setting_value);
