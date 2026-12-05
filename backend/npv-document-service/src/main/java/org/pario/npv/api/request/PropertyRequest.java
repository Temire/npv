package org.pario.npv.api.request;

import lombok.Value;
import org.pario.npv.model.enums.PropertyTitle;
import org.pario.npv.model.enums.PropertyType;

import java.time.LocalDate;
import java.util.List;

/*
 * Created by Temire - 14/05/2024 (15:49)
 */
@Value
public class PropertyRequest {
    String title;
    String buyerLastName;
    String buyerFirstName;
    String buyerAddress;
    String sellerLastName;
    String sellerFirstName;
    String sellerAddress;
    String propertyAddress;
    String city;
    String lgaOrProvince;
    String state;
    String country;
    double cost;
    LocalDate dateOfTransaction;
    String closestLandmark;
    String uploadedBy;
    String uploaderName;
    String uploaderAddress;
    String uploaderEmail;
    String uploaderPhone;
    String relationshipToParties;
    String consentLetterUrl;
    String mainPropertyImageUrl;
    String propertyImageUrl1;
    String propertyImageUrl2;
    PropertyType propertyType;
    PropertyTitle propertyTitle;
    long userId;
    List<DocumentRequest>documents;
}
