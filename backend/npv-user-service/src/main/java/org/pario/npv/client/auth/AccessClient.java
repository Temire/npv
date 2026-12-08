package org.pario.npv.client.auth;

import org.pario.npv.client.auth.request.AuthRequest;
import org.pario.npv.client.auth.request.CreateUserRequest;
import org.pario.npv.client.auth.request.ManageRequest;
import org.pario.npv.client.auth.request.UpdateRequest;
import org.pario.npv.client.auth.response.AuthResponse;
import org.pario.npv.client.auth.response.CreateUserResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

/*
 * Created by Temire - 01/04/2024 (20:46)
 */
@HttpExchange(url = "auth", accept = MediaType.APPLICATION_JSON_VALUE, contentType = MediaType.APPLICATION_JSON_VALUE)
public interface AccessClient {
    @PostExchange(value = "/recovery/request")
    org.pario.npv.api.user.RecoveryApi.Challenge requestRecovery(@RequestBody org.pario.npv.api.user.RecoveryApi.Request request);
    @PostExchange(value = "/recovery/verify")
    org.pario.npv.api.user.RecoveryApi.Proof verifyRecovery(@RequestBody org.pario.npv.api.user.RecoveryApi.Verify request);
    @PostExchange(value = "/recovery/reset")
    org.pario.npv.api.user.RecoveryApi.ResetResult resetPassword(@RequestBody org.pario.npv.api.user.RecoveryApi.Reset request);

    @PostExchange(value = "/update")
    Void updatePassword(@RequestBody org.pario.npv.client.auth.request.PasswordUpdate request,
                        @org.springframework.web.bind.annotation.RequestHeader("Authorization") String authorization);

    @PostExchange(value = "/signup")
    CreateUserResponse createUser(@RequestBody CreateUserRequest request);

    @PostExchange(value = "/authenticate")
    AuthResponse authenticate(@RequestBody AuthRequest request);

    @PostExchange(value = "/session/refresh")
    AuthResponse refreshSession(@RequestBody org.pario.npv.client.auth.request.SessionRefreshRequest request);

    @PostExchange(value = "/update")
    Void updateUser(@RequestBody UpdateRequest request);


    @PostExchange(value = "/manage")
    Void manage(@RequestBody ManageRequest request);
}
