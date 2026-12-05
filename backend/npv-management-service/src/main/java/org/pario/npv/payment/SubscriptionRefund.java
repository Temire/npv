package org.pario.npv.payment;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.pario.npv.payment.enums.CurrencyCode;
import org.pario.npv.payment.enums.RefundOrigin;
import org.pario.npv.payment.enums.RefundStatus;

import java.time.Instant;

/**
 * A refund owed on a subscription payment.
 *
 * <p>The row is the administrator's work item: cancellations that qualify for a refund
 * land here as PENDING_REVIEW, and the actual money movement is a separate, explicitly
 * administrator-triggered step because it may need manual work at the provider.
 */
@Getter
@Setter
@Entity
@Table(name = "subscription_refunds")
public class SubscriptionRefund {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The subscription term being refunded. */
    @Column(nullable = false)
    private long userSubscriptionId;

    @Column(nullable = false)
    private long userId;

    private String userEmail;

    /** Our own transaction reference, which is also the reference sent to the provider. */
    @Column(nullable = false)
    private String transactionRef;

    /** The reference the provider echoed back, used when asking it to refund. */
    private String providerTransactionRef;

    /** Amount to refund in the currency minor unit. */
    @Column(nullable = false)
    private long amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CurrencyCode currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RefundStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RefundOrigin origin;

    /** Why the refund is due, shown to the administrator. */
    @Column(length = 1000)
    private String reason;

    /** Note recorded by the administrator when processing, rejecting, or raising it. */
    @Column(length = 1000)
    private String adminNote;

    /** Identity of the administrator who acted, taken from the bearer token. */
    private String decidedBy;
    private Instant decidedAt;

    /** Identifier the provider assigned to the refund. */
    private String providerRefundId;

    /** Unique merchant reference committed before dispatch, for read-only recovery. */
    @Column(unique = true, length = 64)
    private String dispatchReference;

    @Column(columnDefinition = "TEXT")
    private String providerResponse;

    @CreationTimestamp
    @Column(updatable = false, name = "created_at")
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;

    @Transient
    public boolean awaitingDecision() {
        return status == RefundStatus.PENDING_REVIEW;
    }
}
