package org.pario.npv.api.response;

import lombok.Builder;
import lombok.Value;
import org.pario.npv.model.enums.SubscriptionCycle;

import java.util.List;

@Value
@Builder(toBuilder = true)
public class AvailableSubscription {
    Long id;

    String name;
    String description;
    long amount;
    String subscriptionType;
    List<SubscriptionCycleMap> subscriptionCycles;
}
