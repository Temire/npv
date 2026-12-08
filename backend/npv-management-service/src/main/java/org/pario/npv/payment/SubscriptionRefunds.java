package org.pario.npv.payment;

import org.pario.npv.payment.enums.RefundStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubscriptionRefunds extends JpaRepository<SubscriptionRefund, Long> {

    Page<SubscriptionRefund> findByStatusOrderByCreatedAtAsc(RefundStatus status, Pageable pageable);

    Page<SubscriptionRefund> findByStatusInOrderByCreatedAtDesc(List<RefundStatus> statuses, Pageable pageable);

    List<SubscriptionRefund> findByUserIdOrderByCreatedAtDesc(long userId);

    Optional<SubscriptionRefund> findByTransactionRefAndStatusIn(String transactionRef, List<RefundStatus> statuses);

    boolean existsByUserSubscriptionIdAndStatusIn(long userSubscriptionId, List<RefundStatus> statuses);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select r from SubscriptionRefund r where r.id = :id")
    Optional<SubscriptionRefund> findLockedById(@org.springframework.data.repository.query.Param("id") long id);

    long countByStatus(RefundStatus status);
}
