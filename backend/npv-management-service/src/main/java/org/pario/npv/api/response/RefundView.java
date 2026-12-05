package org.pario.npv.api.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;
import org.pario.npv.payment.SubscriptionRefund;
import org.pario.npv.payment.enums.RefundOrigin;
import org.pario.npv.payment.enums.RefundStatus;

import java.time.Instant;

/**
 * A refund as the administrator sees it.
 *
 * <p>Deliberately narrower than the entity: the stored provider response is an audit
 * record and is not published to the admin client.
 */
@Value
@Builder(toBuilder = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RefundView {

    Long id;
    long userId;
    String userEmail;
    long userSubscriptionId;
    String transactionRef;
    long amount;
    String currency;
    RefundStatus status;
    RefundOrigin origin;
    String reason;
    String adminNote;
    String decidedBy;
    Instant decidedAt;
    String providerRefundId;
    Instant createdAt;

    public static RefundView of(SubscriptionRefund refund) {
        return RefundView.builder()
                .id(refund.getId())
                .userId(refund.getUserId())
                .userEmail(refund.getUserEmail())
                .userSubscriptionId(refund.getUserSubscriptionId())
                .transactionRef(refund.getTransactionRef())
                .amount(refund.getAmount())
                .currency(refund.getCurrency() == null ? null : refund.getCurrency().name())
                .status(refund.getStatus())
                .origin(refund.getOrigin())
                .reason(refund.getReason())
                .adminNote(refund.getAdminNote())
                .decidedBy(refund.getDecidedBy())
                .decidedAt(refund.getDecidedAt())
                .providerRefundId(refund.getProviderRefundId())
                .createdAt(refund.getCreatedAt())
                .build();
    }
}
