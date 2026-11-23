package org.pario.npv.api.responses;

import lombok.Builder;
import lombok.Value;

/*
 * Created by Temire - 08/05/2024 (21:13)
 */
@Value
@Builder
public class RegistrationResponse {
    String email;
    String fullName;
    String createdDate;
    String role;
}
