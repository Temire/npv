CREATE TABLE platform_settings (
    setting_key VARCHAR(100) PRIMARY KEY,
    setting_value VARCHAR(255) NOT NULL
);
INSERT INTO platform_settings (setting_key, setting_value) VALUES ('support_email', 'support@pario.ng');

CREATE TABLE notification_preferences (
    user_email VARCHAR(255) PRIMARY KEY,
    news BOOLEAN NOT NULL DEFAULT FALSE,
    research BOOLEAN NOT NULL DEFAULT FALSE,
    reminders BOOLEAN NOT NULL DEFAULT FALSE,
    property_clicks BOOLEAN NOT NULL DEFAULT FALSE,
    activities BOOLEAN NOT NULL DEFAULT FALSE
);
