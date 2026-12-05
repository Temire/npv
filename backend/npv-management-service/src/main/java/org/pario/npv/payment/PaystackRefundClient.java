package org.pario.npv.payment;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

/**
 * Paystack's refund API.
 *
 * <p>Separate from {@link PaystackClient} because refunds sit under {@code /refund} rather
 * than {@code /transaction}. The provider queues a refund rather than completing it inline,
 * so the create call returning 200 means accepted, not paid out; {@link #fetch(String)}
 * reports the eventual outcome.
 */
@HttpExchange(url = "/refund", accept = MediaType.APPLICATION_JSON_VALUE, contentType = MediaType.APPLICATION_JSON_VALUE)
public interface PaystackRefundClient {

    @PostExchange
    RefundResponse create(@RequestBody CreateRefund refund);

    @GetExchange("/{id}")
    RefundResponse fetch(@PathVariable String id);

    @GetExchange
    RefundListResponse findByReference(@RequestParam("reference") String reference);
}
