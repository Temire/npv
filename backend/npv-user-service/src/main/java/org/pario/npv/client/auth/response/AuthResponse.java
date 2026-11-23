package org.pario.npv.client.auth.response;

import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;
import org.pario.npv.model.AuthJwt;

/*
 * Created by Temire - 01/04/2024 (11:16)
 */
@Value
@Builder
@Jacksonized
public class AuthResponse {
    String token;
    long expiresIn;
}
