package org.pario.npv.payment;

import org.springframework.data.repository.CrudRepository;
import java.util.Optional;

public interface SearchPayments extends CrudRepository<SearchPayment, Long> {
    Optional<SearchPayment> findByReference(String reference);
}
