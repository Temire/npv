package org.pario.npv.model;

/*
 * Created by Temire - 22/03/2024 (06:54)
 */

import lombok.Builder;
import lombok.Value;
import org.pario.npv.model.enums.IdType;
import org.pario.npv.model.enums.KycStatus;
import org.pario.npv.model.enums.RegistrationStatus;
import org.pario.npv.model.enums.Role;
import org.springframework.data.annotation.*;
import org.springframework.data.relational.core.mapping.Table;

import java.util.Date;

@Value
@Builder(toBuilder = true)
@Table("users")
public class User {
    @Id
    Long id;
    String firstName;
    String middleName;
    String lastName;
    String gender;
    String phone;
    String email;
    String password;
    String profilePicture; // Store file path or byte array
    IdType idType;
    String idNumber;
    String idFile;
    String addressLine1; // Add address fields
    String addressLine2;
    String city;
    String state;
    String country;
    String postalCode;
    String proofOfAddress;
    RegistrationStatus registrationStatus;
    KycStatus kycStatus;
    boolean isKycComplete;
    Role role;
    boolean active;

    @CreatedDate
    Date createdDate;
    @LastModifiedDate
    Date modifiedDate;

    @CreatedBy
    String createdBy;

    @LastModifiedBy
    String modifiedBy;
}

