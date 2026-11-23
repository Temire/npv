package org.pario.npv.api.user.response;

import lombok.Builder;
import lombok.Value;
import org.pario.npv.model.AdminUser;
import org.pario.npv.model.User;
import org.pario.npv.model.enums.RegistrationStatus;

/*
 * Created by Temire - 22/03/2024 (16:51)
 */
@Value
@Builder
public class AuthUser {
    long id;
    String fullName;
    String phone;
    String email;
    RegistrationStatus registrationStatus;
    String addressLine1; // Add address fields
    String addressLine2;
    String city;
    String state;
    String country;
    boolean active;

    public static AuthUser of(User user){
        return AuthUser.builder()
                .email(user.getEmail())
                .fullName(user.getFirstName() + " "+ user.getLastName())
                .phone(user.getPhone())
                .registrationStatus(user.getRegistrationStatus())
                .id(user.getId())
                .addressLine1(user.getAddressLine1())
                .addressLine2(user.getAddressLine2())
                .city(user.getCity())
                .country(user.getCountry())
                .state(user.getState())
                .build();
    }

    public static AuthUser of(AdminUser user){
        return AuthUser.builder()
                .email(user.getEmail())
                .fullName(user.getFirstName() + " "+ user.getLastName())
                .phone(user.getPhone())
                .id(user.getId())
                .active(user.isActive())
                .build();
    }
}
