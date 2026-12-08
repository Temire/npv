package org.pario.npv.payment;

import jakarta.persistence.LockModeType;
import org.pario.npv.payment.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SearchPayments extends JpaRepository<SearchPayment, Long> {
    Optional<SearchPayment> findByReference(String reference);

    /**
     * A customer's paid one-time purchases, oldest first, so the longest-held purchase is
     * consumed before a newer one.
     */
    List<SearchPayment> findByUserEmailIgnoreCaseAndStatusOrderByVerifiedAtAsc(String userEmail, PaymentStatus status);

    /**
     * Takes the purchase row for update before its single search or single report is spent,
     * so two concurrent requests cannot both read it as unused.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from SearchPayment p where p.id = :id")
    Optional<SearchPayment> findLockedById(@Param("id") long id);
}
