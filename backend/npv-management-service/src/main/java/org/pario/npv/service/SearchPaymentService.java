package org.pario.npv.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.pario.npv.api.response.SearchPaymentResponse;
import org.pario.npv.exception.PaymentFailedException;
import org.pario.npv.payment.*;
import org.pario.npv.payment.enums.PaymentStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SearchPaymentService {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final SearchPayments payments;
    private final PaystackClient paystack;
    @Value("${payment.search.amount-kobo}") private long amountKobo;
    /**
     * Board definition of a one-time purchase: one search returning up to this many
     * results, plus one downloadable report of those results. Stamped onto each purchase so
     * a later change to the configured cap cannot retroactively shrink what someone bought.
     */
    @Value("${payment.search.result-cap:10}") private long resultCap;

    public SearchPaymentResponse initialize(String userEmail) {
        if (userEmail == null || userEmail.isBlank()) throw new PaymentFailedException("Authenticated user is required");
        if (amountKobo <= 0) throw new IllegalStateException("payment.search.amount-kobo must be configured as a positive amount");
        String ref = UUID.randomUUID().toString();
        var init = IntializeTransaction.builder().amount(Long.toString(amountKobo)).email(userEmail)
                .currency("NGN").reference(ref).channels(new String[]{"card", "bank", "ussd", "bank_transfer"}).build();
        var response = paystack.initializeTransaction(init);
        if (response == null || !response.isStatus() || response.getData() == null
                || !ref.equals(response.getData().getReference()) || response.getData().getAuthorizationUrl() == null) {
            throw new PaymentFailedException("Payment service could not be initiated");
        }
        SearchPayment payment = new SearchPayment();
        payment.setReference(ref);
        payment.setUserEmail(userEmail);
        payment.setAmountKobo(amountKobo);
        payment.setCurrency("NGN");
        payment.setStatus(PaymentStatus.PENDING);
        payment.setCheckoutUrl(response.getData().getAuthorizationUrl());
        payment.setAccessCode(response.getData().getAccessCode());
        payment.setResultCap(resultCap);
        payments.save(payment);
        return SearchPaymentResponse.builder().reference(ref).checkoutUrl(payment.getCheckoutUrl())
                .status(payment.getStatus().name()).paid(false).build();
    }

    @Transactional
    public SearchPaymentResponse verify(String reference, String userEmail) {
        SearchPayment payment = payments.findByReference(reference)
                .orElseThrow(() -> new PaymentFailedException("Unknown payment reference"));
        if (!payment.getUserEmail().equalsIgnoreCase(userEmail)) throw new PaymentFailedException("Payment reference does not belong to this user");
        if (payment.getStatus() != PaymentStatus.SUCCESSFUL) {
            VerifyTransaction verified = paystack.verify(reference);
            var data = verified == null ? null : verified.getData();
            boolean valid = verified != null && verified.isStatus() && data != null
                    && reference.equals(data.getReference()) && "success".equalsIgnoreCase(data.getStatus())
                    && data.getAmount() == payment.getAmountKobo() && payment.getCurrency().equalsIgnoreCase(data.getCurrency());
            if (!valid) {
                if (data != null && "failed".equalsIgnoreCase(data.getStatus())) {
                    payment.setStatus(PaymentStatus.FAILED);
                    payments.save(payment);
                }
                return SearchPaymentResponse.builder().reference(reference).status(payment.getStatus().name()).paid(false).build();
            }
            payment.setStatus(PaymentStatus.SUCCESSFUL);
            payment.setVerifiedAt(java.time.Instant.now());
            payments.save(payment);
        }
        return SearchPaymentResponse.builder().reference(reference).status(payment.getStatus().name()).paid(true).build();
    }
}
