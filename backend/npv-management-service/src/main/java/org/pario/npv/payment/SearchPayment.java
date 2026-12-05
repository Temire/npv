package org.pario.npv.payment;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.pario.npv.payment.enums.PaymentStatus;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "search_payments")
public class SearchPayment {
    @Id @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;
    @Column(nullable = false, unique = true)
    private String reference;
    @Column(nullable = false)
    private String userEmail;
    @Column(nullable = false)
    private long amountKobo;
    @Column(nullable = false)
    private String currency;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;
    private String checkoutUrl;
    private String accessCode;
    private Instant verifiedAt;

    /**
     * Board definition of a one-time purchase: one search returning up to this many
     * results, plus one downloadable report of those results.
     */
    @Column(nullable = false)
    private long resultCap;

    /** The single search this purchase grants, once consumed. */
    private boolean searchUsed;
    private Instant searchUsedAt;

    /** The single report download this purchase grants, once consumed. */
    private boolean reportDownloaded;
    private Instant reportDownloadedAt;

    @Transient
    public boolean paid() {
        return status == PaymentStatus.SUCCESSFUL;
    }

    @Transient
    public boolean searchAvailable() {
        return paid() && !searchUsed;
    }

    /**
     * The report is a report <em>of those results</em>, so it only becomes available
     * once the search it describes has been run.
     */
    @Transient
    public boolean reportAvailable() {
        return paid() && searchUsed && !reportDownloaded;
    }
}

