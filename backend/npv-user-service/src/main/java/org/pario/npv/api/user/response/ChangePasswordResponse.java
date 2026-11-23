package org.pario.npv.api.user.response;

import lombok.Builder;
import lombok.Value;
import org.pario.npv.model.enums.ChangeEvent;

/*
 * Created by Temire - 03/07/2024 (20:57)
 */
@Value
@Builder
public class ChangePasswordResponse {
    String message;
    ChangeEvent changeEvent;
}
