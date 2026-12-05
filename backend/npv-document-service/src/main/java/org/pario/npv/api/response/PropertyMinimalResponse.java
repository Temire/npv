package org.pario.npv.api.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/*
 * Minimal property response for search results
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PropertyMinimalResponse {
    private String city;
    private String lgaOrProvince;
}
