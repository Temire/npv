package org.pario.npv.repository;

import org.pario.npv.model.IssuedSearchReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IssuedSearchReports extends JpaRepository<IssuedSearchReport, String> {

    /** The report issued for this search, to its owner only. */
    Optional<IssuedSearchReport> findBySearchIdAndUserEmailIgnoreCase(String searchId, String userEmail);
}
