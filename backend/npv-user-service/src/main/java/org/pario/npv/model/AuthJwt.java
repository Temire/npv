package org.pario.npv.model;

import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

/*
 * Created by Temire - 01/04/2024 (12:35)
 */
@Value
@Builder
@Jacksonized
public class AuthJwt {
    String token;
    long expiresIn;
}
