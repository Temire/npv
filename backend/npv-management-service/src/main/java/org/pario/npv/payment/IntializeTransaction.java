package org.pario.npv.payment;

import lombok.Builder;
import lombok.Value;

/*
 * Created by Temire - 27/07/2024 (11:31)
 */
@Value
@Builder
public class IntializeTransaction {
    String email;
    String reference;
    String amount;
    String currency;
    String []channels;
}
