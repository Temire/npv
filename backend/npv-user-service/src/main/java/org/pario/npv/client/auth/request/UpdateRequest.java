package org.pario.npv.client.auth.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Value;

/*
 * Created by Temire - 01/04/2024 (19:37)
 */
@Value
@Builder
public class UpdateRequest {
    String password;
    String username;
}
