package org.pario.npv.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * The single report issued for one paid search, stored as it was handed over.
 *
 * <p>Keyed by the search it describes, so the pairing the Board asked for is structural: one
 * search, one report of those results. The snapshot also keeps the report readable by its
 * original payer after a seller later withdraws public-search consent.
 */
@Entity
@Table(name = "issued_search_report_snapshots")
@Getter
@Setter
@NoArgsConstructor
public class IssuedSearchReport {

    /** The {@link IssuedSearch} this report covers. */
    @Id
    @Column(nullable = false, updatable = false, length = 64)
    private String searchId;

    @Column(nullable = false, updatable = false)
    private String userEmail;

    @Column(nullable = false, updatable = false)
    private String keyword;

    /** The one-time purchase reference, when a purchase paid for the search. */
    private String paymentReference;

    @Column(nullable = false, updatable = false)
    private Instant issuedAt;

    @Column(nullable = false, columnDefinition = "LONGTEXT", updatable = false)
    private String reportJson;
}
