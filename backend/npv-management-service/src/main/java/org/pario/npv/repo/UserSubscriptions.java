package org.pario.npv.repo;

import org.pario.npv.model.UserSubscription;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserSubscriptions extends JpaRepository<UserSubscription, Long> {
    Page<UserSubscription> findByUserIdOrderBySubscriptionStartDateDesc(long userId, Pageable pageable);

    Page<UserSubscription> findBySubscriptionIdOrderBySubscriptionStartDateAsc(long subscriptionId, Pageable pageable);


    Page<UserSubscription> findAll(Pageable pageable);

    Optional<UserSubscription> findByUserIdAndActive(long userId, boolean active);

    boolean existsByUserIdAndActive(long userId, boolean active);

    Page<UserSubscription> findByUserId(long id, Pageable pageable);
}