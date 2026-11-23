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
}
