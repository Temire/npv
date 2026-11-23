package org.pario.npv.client.notification.response;

import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

/*
 * Created by Temire - 04/07/2024 (21:15)
 */
@Value
@Builder
@Jacksonized
public class NotificationResponse {
    String message;
}
