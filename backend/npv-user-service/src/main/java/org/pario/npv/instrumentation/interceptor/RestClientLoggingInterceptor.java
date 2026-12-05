package org.pario.npv.instrumentation.interceptor;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.*;
import java.io.IOException;

/** Logs transport metadata only; request/response bodies may contain credentials. */
@Slf4j
public class RestClientLoggingInterceptor implements ClientHttpRequestInterceptor {
    @Override
    public @NonNull ClientHttpResponse intercept(@NonNull HttpRequest request, byte @NonNull [] body,
                                                ClientHttpRequestExecution execution) throws IOException {
        var response = execution.execute(request, body);
        log.info("{} {} -> {}", request.getMethod(), request.getURI().getPath(), response.getStatusCode());
        return response;
    }
}
