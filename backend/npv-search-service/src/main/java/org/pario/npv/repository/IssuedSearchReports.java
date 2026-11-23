package org.pario.npv.repository;

import org.pario.npv.model.IssuedSearchReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IssuedSearchReports extends JpaRepository<IssuedSearchReport, String> {
    Optional<IssuedSearchReport> findByPaymentReferenceAndUserEmailIgnoreCase(String paymentReference, String userEmail);
}
