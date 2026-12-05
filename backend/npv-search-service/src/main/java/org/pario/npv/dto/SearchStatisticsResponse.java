package org.pario.npv.dto;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;

/**
 * DTO for returning search statistics to clients.
 */
@Value
@Builder
public class SearchStatisticsResponse {
    String username;
    Integer year;
    Integer month;
    Long searchCount;
    LocalDateTime lastUpdated;
}
