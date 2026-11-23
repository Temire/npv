package org.pario.npv.client.notification.request;

import lombok.Builder;
import lombok.Value;

/*
 * Created by Temire - 04/07/2024 (21:12)
 */
@Value
@Builder
public class EMail {
    String toEmail;
    String subject;
    String message;
}