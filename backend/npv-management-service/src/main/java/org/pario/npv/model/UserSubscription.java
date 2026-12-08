package org.pario.npv.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.pario.npv.model.enums.SubscriptionStatus;

import java.time.Instant;

/*
 * Created by Temire - 24/06/2024 (10:06)
 */
@Table(name = "user_subscriptions")
@Entity
@Getter
@Setter
public class UserSubscription {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    private long userId;
    private long subscriptionId;
    private long subscriptionCycleId;
    private Instant subscriptionStartDate;
    private Instant subscriptionEndDate;
    private boolean active;

    /**
     * Lifecycle detail behind {@link #active}. Defaults to ACTIVE so rows written before
     * this column existed read back as ordinary active subscriptions.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private SubscriptionStatus status = SubscriptionStatus.ACTIVE;

    /** Searches this term grants. */
    private long searchAllowance;
    /** Searches consumed this term. */
    private long searchesUsed;
    /** Downloadable search reports this term grants. */
    private long reportAllowance;
    /** Reports downloaded this term. */
    private long reportsUsed;

    /** Amount paid for this term in the currency minor unit, surcharge included. */
    private long amountPaid;
    /**
     * Plan price paid for this term, surcharge excluded. Upgrade credit is a share of the
     * plan price, never of the provider surcharge.
     */
    private long planAmountPaid;
    /** Credit carried over from the plan this term upgraded from. */
    private long upgradeCreditApplied;
    /** The subscription this one replaced on upgrade, if any. */
    private Long upgradedFromSubscriptionId;
    /** Transaction reference of the payment that opened this term. */
    private String transactionRef;

    private Instant cancellationRequestedAt;
    /**
     * The moment access actually stops. Equal to {@link #subscriptionEndDate} for a
     * term-end cancellation, and to the cancellation moment for a refunded one.
     */
    private Instant accessEndsAt;

    /**
     * Whether any part of the plan has been used. Tracked even on an unmetered plan,
     * because the cancellation rules turn on it.
     */
    @Transient
    public boolean hasConsumedAllowance() {
        return searchesUsed > 0 || reportsUsed > 0;
    }

    /**
     * An allowance of zero means the plan does not meter that activity, not that it grants
     * none of it. Plans predating metered allowances therefore keep working unchanged.
     */
    @Transient
    public boolean searchMetered() {
        return searchAllowance > 0;
    }

    @Transient
    public boolean reportMetered() {
        return reportAllowance > 0;
    }

    @Transient
    public long remainingSearches() {
        return Math.max(0, searchAllowance - searchesUsed);
    }

    @Transient
    public long remainingReports() {
        return Math.max(0, reportAllowance - reportsUsed);
    }
}
