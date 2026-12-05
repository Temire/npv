
package org.pario.npv.payment;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;



@Value
@Builder
@Jacksonized
public class Customer {

    long id;

    @JsonProperty("first_name")
    String firstName;
    @JsonProperty("last_name")
    String lastName;
    @JsonProperty("email")
    String email;
    @JsonProperty("customer_code")
    String customerCode;
    @JsonProperty("phone")
    String phone;
    @JsonProperty("risk_action")
    String riskAction;
}
