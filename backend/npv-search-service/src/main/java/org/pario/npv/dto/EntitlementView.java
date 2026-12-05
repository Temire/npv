package org.pario.npv.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * What the management service says this customer may currently do. Mirrors the shape that
 * service returns; unknown fields are ignored so the two can be deployed independently.
 */
@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class EntitlementView {
    private String source;
    private boolean searchAvailable;
    private boolean reportAvailable;
    private long searchesRemaining;
    private long reportsRemaining;
    private boolean searchesUnmetered;
    private boolean reportsUnmetered;
    private long resultCap;
    private Long userSubscriptionId;
    private String purchaseReference;
    private Instant accessEndsAt;
    private String message;
}
