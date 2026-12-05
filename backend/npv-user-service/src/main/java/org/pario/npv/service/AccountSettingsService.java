package org.pario.npv.service;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.pario.npv.client.notification.NotificationClient;
import org.pario.npv.client.notification.request.EMail;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AccountSettingsService {
    private final JdbcTemplate jdbc;
    private final NotificationClient notifications;

    public record SupportSettings(@NotBlank @Email @Size(max = 255) String email) {}
    public record SupportMessage(@NotBlank @Size(max = 100) String name,
                                 @NotBlank @Email @Size(max = 255) String email,
                                 @NotBlank @Size(max = 10000) String message) {}
    public record Preferences(@NotNull Boolean news, @NotNull Boolean research,
                              @NotNull Boolean reminders, @NotNull Boolean propertyClicks,
                              @NotNull Boolean activities) {}

    public SupportSettings supportSettings() {
        return new SupportSettings(jdbc.queryForObject(
                "SELECT setting_value FROM platform_settings WHERE setting_key = 'support_email'", String.class));
    }

    public SupportSettings updateSupportSettings(SupportSettings settings) {
        jdbc.update("UPDATE platform_settings SET setting_value = ? WHERE setting_key = 'support_email'", settings.email());
        return supportSettings();
    }

    public void sendSupportMessage(String account, SupportMessage message) {
        notifications.email(EMail.builder().toEmail(supportSettings().email())
                .subject("NPV customer support request")
                .message("Account: " + account + "\nName: " + message.name() + "\nReply to: "
                        + message.email() + "\n\n" + message.message()).build());
    }

    public Preferences preferences(String account) {
        return jdbc.query("SELECT news, research, reminders, property_clicks, activities FROM notification_preferences WHERE user_email = ?",
                (row, index) -> new Preferences(row.getBoolean(1), row.getBoolean(2), row.getBoolean(3), row.getBoolean(4), row.getBoolean(5)), account)
                .stream().findFirst().orElse(new Preferences(false, false, false, false, false));
    }

    public Preferences updatePreferences(String account, Preferences preferences) {
        jdbc.update("INSERT INTO notification_preferences (user_email, news, research, reminders, property_clicks, activities) VALUES (?, ?, ?, ?, ?, ?) "
                        + "ON DUPLICATE KEY UPDATE news = VALUES(news), research = VALUES(research), reminders = VALUES(reminders), property_clicks = VALUES(property_clicks), activities = VALUES(activities)",
                account, preferences.news(), preferences.research(), preferences.reminders(), preferences.propertyClicks(), preferences.activities());
        return preferences;
    }
}
