
package org.pario.npv.payment;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

@Value
@Builder
@Jacksonized
public class Authorization {
    @JsonProperty("authorization_code")
    String authorizationCode;
    @JsonProperty("bin")
    String bin;
    @JsonProperty("last4")
    String last4;
    @JsonProperty("exp_month")
    String expMonth;
    @JsonProperty("exp_year")
    String expYear;
    @JsonProperty("card_type")
    String cardType;
    @JsonProperty("bank")
    String bank;
    @JsonProperty("country_code")
    String countryCode;
    @JsonProperty("brand")
    String brand;
    @JsonProperty("account_name")
    String accountName;
}
