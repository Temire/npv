package org.pario.npv.client.auth.request;

import lombok.Builder;
import lombok.Value;

/*
 * Created by Temire - 24/06/2024 (09:17)
 */
@Value
@Builder
public class ManageRequest {
    String email;
    boolean activeStatus;
}
