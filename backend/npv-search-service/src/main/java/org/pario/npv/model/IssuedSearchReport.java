package org.pario.npv.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "issued_search_reports")
@Getter
@Setter
@NoArgsConstructor
public class IssuedSearchReport {
    @Id
    @Column(nullable = false, updatable = false)
    private String paymentReference;

    @Column(nullable = false, updatable = false)
    private String userEmail;

    @Column(nullable = false, updatable = false)
    private String keyword;

    @Column(nullable = false, updatable = false)
    private Instant issuedAt;

    @Column(nullable = false, columnDefinition = "LONGTEXT", updatable = false)
    private String reportJson;
}
