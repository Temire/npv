package org.pario.npv.repo;

import org.pario.npv.model.EntitlementConsumption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EntitlementConsumptions extends JpaRepository<EntitlementConsumption, Long> {
    Optional<EntitlementConsumption> findByOperationKey(String operationKey);
}
