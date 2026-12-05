package org.pario.npv.repository;

import org.pario.npv.model.IssuedSearch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IssuedSearches extends JpaRepository<IssuedSearch, String> {

    /** The paid search a customer request already bought, if any. */
    Optional<IssuedSearch> findByRequestKey(String requestKey);

    /**
     * Ownership is part of the lookup: another customer asking for this search id gets
     * nothing back rather than someone else's paid results.
     */
    Optional<IssuedSearch> findByIdAndUserEmailIgnoreCase(String id, String userEmail);

    List<IssuedSearch> findByUserEmailIgnoreCaseOrderByCreatedAtDesc(String userEmail);
}
