package org.pario.npv.instrumentation.interceptor;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;

/**
 * Created by Adesegun.Adeyemo on 19/05/2015.
 */
@Slf4j
public class RestClientLoggingInterceptor implements ClientHttpRequestInterceptor {
    public static final String MASK = "REDACTED";

    @Override
    public @NonNull ClientHttpResponse intercept(@NonNull HttpRequest request, byte @NonNull [] body, ClientHttpRequestExecution execution) throws IOException {
        ClientHttpResponse response = null;
        StringBuilder builder = new StringBuilder();
        String uri = request.getURI().toString();
        builder
                .append(request.getMethod())
                .append(" ")
                .append(uri)
                .append("\n")
                .append(getHeaders(request.getHeaders().toSingleValueMap()))
                .append("\n");
        try {
            response = execution.execute(request, body);
        } finally {
            String reqBody;
            String resBody;
            if (body.length > 0) {
                reqBody = new String(body);
                builder
                        .append(reqBody)
                        .append("\n");
            }
            if (Objects.nonNull(response)) {
                resBody = getResponseBody(response);
                if (StringUtils.hasText(resBody)) {
                    builder
                            .append("\n")
                            .append(response.getStatusCode())
                            .append("\n")
                            .append(getHeaders(response.getHeaders().toSingleValueMap()))
                            .append("\n")
                            .append(resBody)
                            .append("\n");
                }
            }
            log.info(builder.toString());
        }
        return response;
    }

    private String getResponseBody(ClientHttpResponse response) {
        try {
            return StreamUtils.copyToString(response.getBody(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            log.error(ex.getMessage());
        }
        return null;
    }

    private static String getHeaders(Map<String, String> map) {
        StringBuilder builder = new StringBuilder();
        map.forEach((k, v) -> {
            if ("Authorization".equalsIgnoreCase(k)) {
                builder.append(k).append(": ").append(MASK)
                        .append("\n");
            } else if ("Cookie".equalsIgnoreCase(k)) {
                builder.append(k).append(": ").append(MASK)
                        .append("\n");
            } else {
                builder.append(k).append(": ").append(v)
                        .append("\n");
            }
        });
        return builder.toString();
    }
}
