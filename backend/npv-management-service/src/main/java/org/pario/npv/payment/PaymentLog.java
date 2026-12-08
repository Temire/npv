package org.pario.npv.payment;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.boot.Metadata;
import org.pario.npv.payment.enums.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

import java.time.Instant;
import java.util.UUID;

/*
 * Created by Temire - 22/07/2024 (20:33)
 */
@Getter
@Setter
@Entity
@Table(name = "payment_logs")
public class PaymentLog {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @Column(unique = true)
    private UUID transactionRef;
    private long amount;
    private String userEmail;
    private long userId;
    private long subscriptionId;
    private long subscriptionCycleId;
    private long surcharge;
    private  CurrencyCode currency;
    private CountryCode country;

    private PaymentStatus paymentStatus;

    private String responseCode;
    private String responseMessage;
    @Column(columnDefinition = "TEXT")
    private  String providerInitializeResponse;
    @Column(columnDefinition = "TEXT")
    private String providerStatusResponse;

    private  String paystackTransactionAccessCode, paystackCheckoutUrl, paystackTransactionRef;

    private  String paymentRef;

    /**
     * Set when this payment is an upgrade: the subscription term it replaces. Finalising
     * the payment closes that term and opens the new one in its place.
     */
    private Long upgradeFromUserSubscriptionId;

    /**
     * Monetary value of the unused allowance on the replaced plan, already deducted from
     * {@link #amount}. Kept so the new term can record the credit it opened with.
     */
    private long upgradeCredit;

    @CreatedDate
    private Instant createdAt;
    @LastModifiedDate
    private Instant updatedAt;
    @LastModifiedBy
    private String updatedBy;
}
