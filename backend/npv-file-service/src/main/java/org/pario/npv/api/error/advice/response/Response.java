package org.pario.npv.api.error.advice.response;

/*
 * Created by Temire - 25/03/2024 (03:04)
 */

import lombok.Value;

import java.util.List;

@Value
public class Response {
    String responseCode;
    String responseMessage;
    List<Error> errors;
}
