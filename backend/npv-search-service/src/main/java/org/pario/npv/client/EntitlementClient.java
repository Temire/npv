package org.pario.npv.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.dto.EntitlementView;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

/**
 * Asks the management service what a customer has paid for, and spends it there.
 *
 * <p>Entitlements live with the money, so this service never decides on its own that a search
 * is covered. The customer's own bearer token is forwarded, which is also what stops one
 * customer's allowance being spent on another's search: the owner is taken from the token.
 */
@Slf4j
@Component
public class EntitlementClient {

    private static final String ENTITLEMENT_PATH = "/api/v1/subscription/user/me/entitlement";

    private final RestClient.Builder restClientBuilder;
    private final ObjectMapper objectMapper;
    private final String managementServiceBaseUrl;

    public EntitlementClient(RestClient.Builder restClientBuilder, ObjectMapper objectMapper,
                             @Value("${management-service.base-url:http://localhost:8594}") String managementServiceBaseUrl) {
        this.restClientBuilder = restClientBuilder;
        this.objectMapper = objectMapper;
        this.managementServiceBaseUrl = managementServiceBaseUrl;
    }

    /** Reads the entitlement without spending any of it. */
    public EntitlementView entitlement(String authorization) {
        try {
            return restClientBuilder.build().get()
                    .uri(managementServiceBaseUrl + ENTITLEMENT_PATH)
                    .header("Authorization", authorization)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        throw denied(response.getStatusCode(), read(response));
                    })
                    .body(EntitlementView.class);
        } catch (ResponseStatusException known) {
            throw known;
        } catch (Exception unreachable) {
            throw unavailable(unreachable);
        }
    }

    /**
     * Spends one covered search. {@code operationKey} identifies the customer request, so a
     * retry after a lost response costs nothing extra.
     */
    public EntitlementView consumeSearch(String authorization, String operationKey) {
        return spend("/search", authorization, operationKey);
    }

    /** Spends one covered report download. */
    public EntitlementView consumeReport(String authorization, String operationKey) {
        return spend("/report", authorization, operationKey);
    }

    private EntitlementView spend(String suffix, String authorization, String operationKey) {
        try {
            return restClientBuilder.build().post()
                    .uri(managementServiceBaseUrl + ENTITLEMENT_PATH + suffix + "?operationKey={key}", operationKey)
                    .header("Authorization", authorization)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        throw denied(response.getStatusCode(), read(response));
                    })
                    .body(EntitlementView.class);
        } catch (ResponseStatusException known) {
            throw known;
        } catch (Exception unreachable) {
            throw unavailable(unreachable);
        }
    }

    /**
     * A refusal from management is a payment problem, not a server fault, so it comes back as
     * 402 with the reason management gave. Authentication failures keep their own status.
     */
    private ResponseStatusException denied(HttpStatusCode status, String reason) {
        if (status.value() == HttpStatus.UNAUTHORIZED.value() || status.value() == HttpStatus.FORBIDDEN.value()) {
            return new ResponseStatusException(HttpStatus.valueOf(status.value()),
                    reason == null ? "Not permitted" : reason);
        }
        if (status.is5xxServerError()) {
            return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Payment and allowance checks are temporarily unavailable");
        }
        return new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, reason == null
                ? "A paid plan or purchase is required for this search" : reason);
    }

    private ResponseStatusException unavailable(Exception cause) {
        log.warn("Entitlement check against the management service failed", cause);
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Payment and allowance checks are temporarily unavailable");
    }

    /** Pulls the human-readable reason out of the management service's error body. */
    private String read(org.springframework.http.client.ClientHttpResponse response) {
        try {
            String body = new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8);
            if (body.isBlank()) {
                return null;
            }
            JsonNode root = objectMapper.readTree(body);
            JsonNode errors = root.path("errors");
            if (errors.isArray() && !errors.isEmpty() && errors.get(0).hasNonNull("message")) {
                return errors.get(0).get("message").asText();
            }
            if (root.hasNonNull("responseMessage")) {
                return root.get("responseMessage").asText();
            }
            return null;
        } catch (Exception unreadable) {
            return null;
        }
    }
}
