package org.pario.npv.client.notification.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

/*
 * Created by Temire - 04/07/2024 (21:15)
 */
@Value
@Builder
@Jacksonized
@JsonIgnoreProperties(ignoreUnknown = true)
public class NotificationResponse {
    String message;
}
