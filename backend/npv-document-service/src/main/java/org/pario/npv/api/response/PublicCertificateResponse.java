package org.pario.npv.api.response;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class PublicCertificateResponse {
    String claimantName;
}
