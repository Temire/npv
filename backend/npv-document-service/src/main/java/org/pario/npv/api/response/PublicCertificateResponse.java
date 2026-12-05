package org.pario.npv.api.response;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;

/**
 * What anyone holding a certificate of submission may check about it.
 *
 * <p>Deliberately narrow: the claimant's name, the registration date and whether the stamp code
 * on the certificate belongs to it. The property address, the parties and the documents are not
 * returned, so a certificate number cannot be used to read the register.
 */
@Value
@Builder
public class PublicCertificateResponse {
    String claimantName;

    String certificateNo;

    LocalDateTime registeredDate;

    /** True when the stamp code presented with the request belongs to this certificate. */
    boolean stampVerified;
}
