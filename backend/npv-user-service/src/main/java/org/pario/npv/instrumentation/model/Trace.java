package org.pario.npv.instrumentation.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

/**
 * Created by Adesegun.Adeyemo on 20/08/2023
 */
@Value
@Builder(toBuilder = true)
@Jacksonized
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Trace {
    String userAgent;
    String transactionRef;
    String clientId;
    String userId;
    String iswId;
    String httpUri;
    String httpMethod;
    String httpRequestParams;
    String requestBody;
    String responseBody;
    String httpStatusCode;
    Long duration;
    String responseCode;
    String callerName;
    String callerIp;
    Integer callerPort;
    String hostName;
    String hostIp;
    Integer hostPort;
    String exception;
}
