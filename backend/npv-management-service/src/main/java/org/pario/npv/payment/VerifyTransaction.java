package org.pario.npv.payment;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

/*
 * Created by Temire - 31/07/2024 (19:07)
 */
@Value
@Builder
@Jacksonized
@JsonIgnoreProperties(ignoreUnknown = true)
public class VerifyTransaction {
    boolean status;
    String message;
    String event;
    Data data;
}
