package org.pario.npv.repo;

import org.pario.npv.model.SubscriptionCycleMapping;
import org.pario.npv.model.enums.SubscriptionCycle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubscriptionCycleMappings extends JpaRepository<SubscriptionCycleMapping, Long> {

    List<SubscriptionCycleMapping> findBySubscriptionId(Long subscriptionId);

    boolean existsBySubscriptionIdAndSubscriptionCycle(Long subscriptionId, SubscriptionCycle subscriptionCycle);

}