package org.pario.npv.api.user.response;

import lombok.Builder;
import lombok.Value;
import org.pario.npv.model.AuthJwt;

/*
 * Created by Temire - 22/03/2024 (16:50)
 */
@Value
@Builder
public class LoginResponse {
    AuthUser user;
    AuthJwt jwt;
}
