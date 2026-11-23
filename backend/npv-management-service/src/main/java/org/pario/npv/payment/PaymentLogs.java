package org.pario.npv.payment;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/*
 * Created by Temire - 21/07/2024 (21:02)
 */
@Repository
public interface PaymentLogs extends CrudRepository<PaymentLog, Long> {
    Optional<PaymentLog> findByPaymentRef(String requestRef);

    Optional<PaymentLog> findByTransactionRef(UUID transactionRef);
}