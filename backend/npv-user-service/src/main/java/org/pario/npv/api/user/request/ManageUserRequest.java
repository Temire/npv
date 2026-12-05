package org.pario.npv.api.user.request;

import lombok.Value;

/*
 * Created by Temire - 24/06/2024 (08:46)
 */
@Value
public class ManageUserRequest {
    long userId;
    boolean activeStatus;
}
