package org.pario.npv.model;

import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

import java.util.List;

/*
 * Created by Temire - 25/03/2024 (03:04)
 */
@Value
@Builder
@Jacksonized
public class Response {
    String responseCode;
    String responseMessage;
    List<Error> errors;
}
