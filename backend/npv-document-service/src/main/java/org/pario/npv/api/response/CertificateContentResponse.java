package org.pario.npv.api.response;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;
import java.util.List;

/**
 * A certificate of submission, as the product owner specified it.
 *
 * <p>The wording is composed on the server rather than in the browser so that the certificate a
 * customer downloads, the one an admin sees and anything printed from it are the same document.
 */
@Value
@Builder
public class CertificateContentResponse {

    /** The certificate of submission number, and the unique title identification number. */
    String certificateNo;

    long propertyId;

    /** The date the admin approved the submission. */
    LocalDateTime registeredDate;

    /** The current buyer, whose interest was registered. */
    String owner;

    /** Who uploaded and registered the submission. */
    String registeredBy;

    /** Where the land is. */
    String location;

    /**
     * The opening statement: on this date, this person's interest in land at this address was
     * registered by this uploader.
     */
    String statement;

    /** One line per document that was actually submitted, in the specified order. */
    List<String> documentsSubmitted;

    String signatory;

    /**
     * The stamp's authentication code: derived from this record, so it cannot be moved to
     * another certificate, and not reproducible without the issuing key.
     */
    String verificationCode;

    /** Where a holder of this certificate can be checked against the register. */
    String verificationUrl;
}
