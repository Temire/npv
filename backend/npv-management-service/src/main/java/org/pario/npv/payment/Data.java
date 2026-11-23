package org.pario.npv.payment;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

import java.util.Map;

/*
 * Created by Temire - 27/07/2024 (11:35)
 */
@Value
@Builder
@Jacksonized
public class Data {

    @JsonProperty("authorization_url")
    String authorizationUrl;
    @JsonProperty("access_code")
    String accessCode;
    @JsonProperty("reference")
    String reference;

    @JsonProperty("id")
    long id;
    @JsonProperty("domain")
    String domain;
    @JsonProperty("status")
    String status;
    @JsonProperty("amount")
    long amount;
    @JsonProperty("message")
    String message;
    @JsonProperty("gateway_response")
    String gatewayResponse;
    @JsonProperty("paid_at")
    String paidAt;
    @JsonProperty("created_at")
    String createdAt;
    @JsonProperty("channel")
    String channel;
    @JsonProperty("currency")
    String currency;
    @JsonProperty("ip_address")
    String ipAddress;
    Map<String, Object> log;
    Customer customer;
    Authorization authorization;
}
