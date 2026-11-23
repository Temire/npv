package org.pario.npv.repo;

import org.pario.npv.model.Subscription;
import org.pario.npv.model.SubscriptionType;
import org.pario.npv.model.enums.SubscriptionCycle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;



public interface Subscriptions extends JpaRepository<Subscription, Long> {
    Page<Subscription> findAll(Pageable pageable);

    boolean existsByNameAndSubscriptionType(String name, SubscriptionType subscriptionType);


    boolean existsByName(String name);
}