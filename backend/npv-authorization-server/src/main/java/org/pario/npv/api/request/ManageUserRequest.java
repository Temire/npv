package org.pario.npv.api.request;

import lombok.Value;

/*
 * Created by Temire - 24/06/2024 (08:46)
 */
@Value
public class ManageUserRequest {
    String email;
    boolean activeStatus;
}
