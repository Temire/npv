package org.pario.npv.client.user;

import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

/*
 * Created by Temire - 22/03/2024 (06:54)
 */
@Value
@Builder
@Jacksonized
public class User {
    Long id;
    String phone;
    String email;
}

