package org.pario.npv.client.auth.response;

import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;
import org.pario.npv.model.UserRole;

/*
 * Created by Temire - 01/04/2024 (13:47)
 */
@Value
@Builder
@Jacksonized
public class CreateUserResponse {
    String email;
    String fullName;
    String createdDate;
    String role;
}
