package org.pario.npv.model;

/*
 * Created by Temire - 14/05/2024 (13:11)
 */

import jakarta.persistence.*;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.pario.npv.model.enums.ApprovalStatus;
import org.pario.npv.model.enums.DocumentType;
import org.pario.npv.model.enums.PropertyTitle;
import org.pario.npv.model.enums.PropertyType;
import org.pario.npv.service.converters.DocumentTypeListConverter;
import org.springframework.cglib.core.Local;

import java.time.LocalDate;
import java.util.List;

@Entity
@Getter
@Setter
@RequiredArgsConstructor
public class PropertyAsset {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        private Long userId;

        // Fields related to property details
        private String title;
        private String buyerLastName;
        private String buyerFirstName;
        private String buyerAddress;
        private String sellerLastName;
        private String sellerFirstName;
        private String sellerAddress;
        private String propertyAddress;
        private double cost;
        private String city;
        private String lgaOrProvince;
        private String state;
        private String country;
        private String closestLandmark;
        private String uploadedBy;
        private String uploaderName;
        private String uploaderAddress;
        private String uploaderEmail;
        private String uploaderPhone;
        private String relationshipToParties;
        private String consentLetterUrl; // Path to consent letter file or URL
        private String mainPropertyImageUrl;
        private String propertyImageUrl1;
        private String propertyImageUrl2;
        private LocalDate dateOfTransaction;
        // Add any additional fields as needed
        @Enumerated(EnumType.STRING)
        @Column(columnDefinition = "VARCHAR(255) DEFAULT 'PENDING'")
        private ApprovalStatus approvalStatus;

        @Enumerated(EnumType.STRING)
        @Column(columnDefinition = "VARCHAR(255) DEFAULT 'CERTIFICATE_OF_OCCUPANCY'")
        private PropertyTitle propertyTitle;

        @Enumerated(EnumType.STRING)
        @Column(columnDefinition = "VARCHAR(255) DEFAULT 'LAND'")
        private PropertyType propertyType;

        @Convert(converter = DocumentTypeListConverter.class)
        private List<DocumentType> documentsToResubmit;
        private String rejectionReason;
        @Column(nullable = false)
        private boolean publicSearchConsent = false;
}
