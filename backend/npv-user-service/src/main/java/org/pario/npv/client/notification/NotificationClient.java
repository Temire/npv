package org.pario.npv.client.notification;

import org.pario.npv.client.notification.request.EMail;
import org.pario.npv.client.notification.request.OTP;
import org.pario.npv.client.notification.response.NotificationResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

/*
 * Created by Temire - 04/07/2024 (21:11)
 */
@HttpExchange(url = "/api/v1/notifications", accept = MediaType.APPLICATION_JSON_VALUE, contentType = MediaType.APPLICATION_JSON_VALUE)
public interface NotificationClient {

    @PostExchange(value = "/send-email")
    NotificationResponse email(@RequestBody EMail request);

    @PostExchange(value = "/send-otp")
    NotificationResponse sendOTP(@RequestBody OTP request);

    @PostExchange(value = "/verify-otp")
    NotificationResponse verifyOTP(@RequestBody OTP request);
}
