package org.pario.npv.api.user.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Value;

/*
 * Created by Temire - 08/08/2024 (21:51)
 */
@Value
public class UpdateAdminUser {
    @NotBlank
    String password;
}
