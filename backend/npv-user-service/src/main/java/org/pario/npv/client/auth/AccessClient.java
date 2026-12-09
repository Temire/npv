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
// Paths are absolute from the authorization server root: a leading "/" in a method path
// replaces any path on the base URL, so the base URL is host-only (see NotificationClient).
@HttpExchange(url = "", accept = MediaType.APPLICATION_JSON_VALUE, contentType = MediaType.APPLICATION_JSON_VALUE)
public interface AccessClient {
    @PostExchange(value = "/auth/recovery/request")
    org.pario.npv.api.user.RecoveryApi.Challenge requestRecovery(@RequestBody org.pario.npv.api.user.RecoveryApi.Request request);
    @PostExchange(value = "/auth/recovery/verify")
    org.pario.npv.api.user.RecoveryApi.Proof verifyRecovery(@RequestBody org.pario.npv.api.user.RecoveryApi.Verify request);
    @PostExchange(value = "/auth/recovery/reset")
    org.pario.npv.api.user.RecoveryApi.ResetResult resetPassword(@RequestBody org.pario.npv.api.user.RecoveryApi.Reset request);

    @PostExchange(value = "/auth/update")
    Void updatePassword(@RequestBody org.pario.npv.client.auth.request.PasswordUpdate request,
                        @org.springframework.web.bind.annotation.RequestHeader("Authorization") String authorization);

    @PostExchange(value = "/auth/signup")
    CreateUserResponse createUser(@RequestBody CreateUserRequest request);

    @PostExchange(value = "/auth/authenticate")
    AuthResponse authenticate(@RequestBody AuthRequest request);

    @PostExchange(value = "/auth/session/refresh")
    AuthResponse refreshSession(@RequestBody org.pario.npv.client.auth.request.SessionRefreshRequest request);

    @PostExchange(value = "/auth/update")
    Void updateUser(@RequestBody UpdateRequest request);


    /** Requires an ADMIN or SUPER_ADMIN token: forward the calling administrator's. */
    @PostExchange(value = "/auth/manage")
    Void manage(@RequestBody ManageRequest request,
                @org.springframework.web.bind.annotation.RequestHeader("Authorization") String authorization);

    /**
     * Creates a staff login with an administrator role (request {@code role}: ADMIN or
     * SUPER_ADMIN). Requires a SUPER_ADMIN token: forward the calling administrator's.
     */
    @PostExchange(value = "/admins")
    Void createAdministrator(@RequestBody CreateUserRequest request,
                             @org.springframework.web.bind.annotation.RequestHeader("Authorization") String authorization);
}
