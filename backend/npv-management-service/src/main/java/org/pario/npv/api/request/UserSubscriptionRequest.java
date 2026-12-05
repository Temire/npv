package org.pario.npv.api.request;

import lombok.Value;
import org.pario.npv.payment.enums.CountryCode;
import org.pario.npv.payment.enums.CurrencyCode;

/*
 * Created by Temire - 24/06/2024 (09:45)
 */
@Value
public class UserSubscriptionRequest {
    long userId;
    String email;
    long subscriptionId;
    long subscriptionCycleId;

    CurrencyCode currency;
    CountryCode country;


}
