package org.pario.npv.dto;

import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;
import org.pario.npv.model.enums.ApprovalStatus;
import org.pario.npv.model.enums.DocumentType;
import org.pario.npv.model.enums.PropertyTitle;
import org.pario.npv.model.enums.PropertyType;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Value
@Builder
@Jacksonized
public class DetailedSearchReport {
    /** The paid search this report describes. */
    String searchId;
    String paymentReference;
    String keyword;
    /** The certificate of submission number the search was filtered to, when one was given. */
    String certificateNumber;
    Instant issuedAt;
    List<PropertyDetails> results;

    @Value
    @Builder
    @Jacksonized
    public static class PropertyDetails {
        long id;
        String title;
        /** The certificate of submission number the approved submission was issued. */
        String certificateNo;
        String buyerFirstName;
        String buyerLastName;
        String buyerAddress;
        String sellerFirstName;
        String sellerLastName;
        String sellerAddress;
        String propertyAddress;
        double cost;
        String city;
        String lgaOrProvince;
        String state;
        String country;
        String closestLandmark;
        String uploadedBy;
        String uploaderName;
        String uploaderAddress;
        String relationshipToParties;
        LocalDate dateOfTransaction;
        ApprovalStatus approvalStatus;
        PropertyTitle propertyTitle;
        PropertyType propertyType;
        List<DocumentType> documentsToResubmit;
    }
}
