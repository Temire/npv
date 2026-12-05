package org.pario.npv.repo;

import org.pario.npv.model.UserSubscription;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface UserSubscriptions extends JpaRepository<UserSubscription, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from UserSubscription s where s.id = :id")
    Optional<UserSubscription> findLockedById(@Param("id") long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from UserSubscription s where s.userId = :userId and s.active = true")
    Optional<UserSubscription> findLockedActiveByUserId(@Param("userId") long userId);
    Page<UserSubscription> findByUserIdOrderBySubscriptionStartDateDesc(long userId, Pageable pageable);

    Page<UserSubscription> findBySubscriptionIdOrderBySubscriptionStartDateAsc(long subscriptionId, Pageable pageable);


    Page<UserSubscription> findAll(Pageable pageable);

    Optional<UserSubscription> findByUserIdAndActive(long userId, boolean active);

    boolean existsByUserIdAndActive(long userId, boolean active);

    Page<UserSubscription> findByUserId(long id, Pageable pageable);

    /** Still-active terms whose end date has passed, for the scheduled term-end sweep. */
    List<UserSubscription> findByActiveTrueAndSubscriptionEndDateLessThanEqual(Instant moment);
}