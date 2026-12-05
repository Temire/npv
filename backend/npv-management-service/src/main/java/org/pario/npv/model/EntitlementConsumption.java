package org.pario.npv.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.pario.npv.model.enums.EntitlementKind;

import java.time.Instant;

/**
 * One spent search or report download, recorded against the caller's operation key.
 *
 * <p>The key makes spending idempotent: a client that retries after a lost response, or two
 * requests racing for the same operation, land on the same row. The unique constraint is the
 * actual guarantee — it is enforced by the database, not by a read-then-write check that two
 * concurrent transactions could both pass.
 */
@Entity
@Table(name = "entitlement_consumptions")
@Getter
@Setter
@NoArgsConstructor
public class EntitlementConsumption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Caller-supplied identity of the operation being paid for. */
    @Column(nullable = false, unique = true, updatable = false, length = 191)
    private String operationKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 16)
    private EntitlementKind kind;

    @Column(nullable = false, updatable = false)
    private String userEmail;

    @Column(nullable = false, updatable = false)
    private long userId;

    /** SUBSCRIPTION or ONE_TIME_PURCHASE, as resolved when the spend happened. */
    @Column(nullable = false, updatable = false, length = 32)
    private String source;

    /** Set when a recurring plan covered the spend. */
    private Long userSubscriptionId;

    /** Set when a one-time purchase covered the spend. */
    private String purchaseReference;

    /** Result cap in force for the search this spend paid for. */
    @Column(nullable = false)
    private long resultCap;

    @Column(nullable = false, updatable = false)
    private Instant consumedAt;
}
