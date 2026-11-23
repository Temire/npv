package org.pario.npv.repo;

import org.pario.npv.model.SubscriptionType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SubscriptionTypes extends JpaRepository<SubscriptionType, Long> {
    Optional<SubscriptionType> findByName(String name);
    boolean existsByName(String name);
}
