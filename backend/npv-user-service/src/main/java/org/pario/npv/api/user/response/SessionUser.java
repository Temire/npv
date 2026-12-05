package org.pario.npv.api.user.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.pario.npv.model.AdminUser;
import org.pario.npv.model.User;
import org.pario.npv.model.enums.RegistrationStatus;

/** Identity needed to start a session; profile details are fetched separately. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SessionUser(long id, String fullName, String email,
                          RegistrationStatus registrationStatus, boolean active) {
    public static SessionUser of(User user) {
        return new SessionUser(user.getId(), user.getFirstName() + " " + user.getLastName(),
                user.getEmail(), user.getRegistrationStatus(), user.isActive());
    }

    public static SessionUser of(AdminUser user) {
        return new SessionUser(user.getId(), user.getFirstName() + " " + user.getLastName(),
                user.getEmail(), null, user.isActive());
    }
}
