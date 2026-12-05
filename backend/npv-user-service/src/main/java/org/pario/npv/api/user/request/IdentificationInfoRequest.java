package org.pario.npv.api.user.request;

/*
 * Created by Temire - 22/03/2024 (10:44)
 */

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import lombok.Value;
import org.pario.npv.model.enums.IdType;

@Value
public class IdentificationInfoRequest {
    @NotNull(message = "User ID is required")
    long userId;
    @NotNull(message = "ID type is required")
    IdType idType;
    @NotBlank(message = "ID number is required")
    String idNumber;
    @NotBlank(message = "File Url is required")
    String fileUrl;
}
