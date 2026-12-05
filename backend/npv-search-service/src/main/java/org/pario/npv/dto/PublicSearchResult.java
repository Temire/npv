package org.pario.npv.dto;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class PublicSearchResult {
    String city;
    String lgaOrProvince;
}
