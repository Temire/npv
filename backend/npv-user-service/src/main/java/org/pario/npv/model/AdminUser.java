package org.pario.npv.model;

/*
 * Created by Temire - 04/07/2024 (23:19)
 */

import lombok.Builder;
import lombok.Value;
import org.pario.npv.model.enums.Role;
import org.springframework.data.annotation.*;
import org.springframework.data.relational.core.mapping.Table;

import java.util.Date;

@Value
@Builder(toBuilder = true)
@Table("admin_users")
public class AdminUser {
    @Id
    Long id;
    String firstName;
    String middleName;
    String lastName;
    String phone;
    String email;
    @com.fasterxml.jackson.annotation.JsonIgnore
    String password;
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

