package org.pario.npv.api.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;
import org.pario.npv.model.UserSubscription;

/*
 * Created by Temire - 07/08/2024 (22:42)
 */
@Value
@Builder(toBuilder = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SubscriptionResponse {
    String checkoutLink;
    String transactionRef;
    String status;
    UserSubscription subscription;
    /** Present on an upgrade: the credit applied and what is actually being charged. */
    UpgradeQuote upgradeQuote;
}
