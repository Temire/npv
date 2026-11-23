package org.pario.npv.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Value;
import org.pario.npv.model.enums.SubscriptionCycle;

/*
 * Created by Temire - 24/06/2024 (09:45)
 */
@Value
public class CreateSubscriptionRequest {
    @NotBlank
    String name;

    String description;

    @NotNull
    @Positive
    long amount;

    @NotNull
    SubscriptionCycle subscriptionCycle;

    @NotBlank
    String subscriptionTypeName;

}
