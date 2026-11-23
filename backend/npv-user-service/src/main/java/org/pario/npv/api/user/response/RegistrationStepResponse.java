package org.pario.npv.api.user.response;

/*
 * Created by Temire - 22/03/2024 (10:13)
 */

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;
import org.pario.npv.model.enums.RegistrationStatus;

@Value
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RegistrationStepResponse {
    RegistrationStatus step;
    RegistrationStatus nextStep;
    long userId;
    // You can add any additional relevant information here
    String email;
    String fullName;
    String createdDate;
    String updatedDate;
    String role;
    String message;
}
