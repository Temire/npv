package org.pario.npv.api.response;

import lombok.Builder;
import lombok.Value;
import org.pario.npv.model.enums.SubscriptionCycle;

import java.io.Serializable;

/**
 * DTO for {@link org.pario.npv.model.SubscriptionCycleMapping}
 */
@Value
@Builder
public class SubscriptionCycleMap implements Serializable {
    long cycleId;
    SubscriptionCycle subscriptionCycle;
    long amount;
}