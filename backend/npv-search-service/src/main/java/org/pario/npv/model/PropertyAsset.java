package org.pario.npv.model;


import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;
import org.pario.npv.model.enums.ApprovalStatus;
import org.pario.npv.model.enums.DocumentType;
import org.pario.npv.model.enums.PropertyTitle;
import org.pario.npv.model.enums.PropertyType;

import java.time.LocalDate;
import java.util.List;

/*
 * Created by Temire - 10/08/2024 (23:53)
 */
@Value
@Builder
@Jacksonized
public class PropertyAsset {
    long id;
    long userId;

    // Fields related to property details
    String title;
    String buyerLastName;
    String buyerFirstName;
    String buyerAddress;
    String sellerLastName;
    String sellerFirstName;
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
    String consentLetterUrl; // Path to consent letter file or URL
    String mainPropertyImageUrl;
    String propertyImageUrl1;
    String propertyImageUrl2;
    LocalDate dateOfTransaction;
    // Add any additional fields as needed

    ApprovalStatus approvalStatus;


    PropertyTitle propertyTitle;


    PropertyType propertyType;

    List<DocumentType> documentsToResubmit;

    String rejectionReason;
    boolean publicSearchConsent;

    /**
     * The certificate of submission number issued when this property was approved.
     *
     * <p>Indexed so a search can be filtered to one certificate: that is the handle an owner
     * hands out ("here is my certificate number, go and check it"), and it identifies exactly
     * one approved submission.
     */
    String certificateNo;
}
