package org.pario.npv.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.pario.npv.model.enums.IssuedSearchStatus;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * One paid search: who bought it, what was asked, and exactly which properties came back.
 *
 * <p>Storing the result identity is what makes the Board's rule enforceable. A report is a
 * report <em>of those results</em>, so it is built from this row rather than by running the
 * search again — a second run could return a different set, which would quietly turn one
 * purchase into an open-ended query.
 *
 * <p>{@code requestKey} is the customer request this search belongs to. It is unique, so a
 * retried or double-submitted request lands on the same paid search instead of buying another.
 */
@Entity
@Table(name = "issued_searches")
@Getter
@Setter
@NoArgsConstructor
public class IssuedSearch {

    @Id
    @Column(nullable = false, updatable = false, length = 64)
    private String id;

    @Column(nullable = false, unique = true, updatable = false, length = 191)
    private String requestKey;

    @Column(nullable = false, updatable = false)
    private String userEmail;

    @Column(nullable = false, updatable = false)
    private String keyword;

    /**
     * The certificate of submission number this search was filtered to, if any.
     *
     * <p>Stored with the search because it is part of what was bought: a replayed request key
     * must present the same criteria, or it would be a different search on someone else's
     * money.
     */
    @Column(updatable = false, length = 191)
    private String certificateNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private IssuedSearchStatus status;

    /** Most results this search may return, as paid for. */
    @Column(nullable = false)
    private long resultCap;

    /** How many it actually returned, never more than the cap. */
    @Column(nullable = false)
    private long resultCount;

    /** SUBSCRIPTION or ONE_TIME_PURCHASE, as the paying entitlement reported. */
    @Column(length = 32)
    private String entitlementSource;

    /** The one-time purchase reference, when a purchase paid for this search. */
    private String purchaseReference;

    /** The matched property ids, in the order they were returned. */
    @Column(columnDefinition = "LONGTEXT")
    private String resultIds;

    /**
     * The result rows as they were handed to the customer, so re-asking for this same search
     * shows what was bought instead of whatever the index holds now.
     */
    @Column(columnDefinition = "LONGTEXT")
    private String resultsJson;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant issuedAt;

    /** When this search's single report was issued, if it has been. */
    private Instant reportIssuedAt;

    public List<Long> results() {
        if (resultIds == null || resultIds.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(resultIds.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(Long::valueOf)
                .toList();
    }

    public void setResults(List<Long> ids) {
        this.resultIds = ids == null ? "" : ids.stream().map(String::valueOf)
                .reduce((left, right) -> left + "," + right).orElse("");
        this.resultCount = ids == null ? 0 : ids.size();
    }

    public boolean issued() {
        return status == IssuedSearchStatus.ISSUED;
    }
}
