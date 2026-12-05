package org.pario.npv.instrumentation.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.instrumentation.PII;
import org.springframework.http.HttpStatusCode;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.security.Principal;
import java.util.Enumeration;
import java.util.Objects;

/**
 * Created by crownus on 7/15/15.
 */
@Slf4j
public class LoggingFilter extends OncePerRequestFilter {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String ISW_ID = "X-ISW-ID";
    public static final String APPLICATION_JSON = "application/json;charset=utf-8";
    public static final String MULTIPART_FORM_DATA = "multipart/form-data";
    public static final String MASK = "REDACTED";

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        request = new RequestWrapper(request);
        response = new ResponseWrapper(response);
        try {
            filterChain.doFilter(request, response);
        } finally {
            String reqBody = getRequestBody((RequestWrapper) request);
            String resBody = getResponseBody((ResponseWrapper) response);
            String user = "anonymous";
            Principal principal = request.getUserPrincipal();
            if (Objects.nonNull(principal)) {
                user = request.getUserPrincipal().getName();
            }
            String iswId = request.getHeader(ISW_ID);
            if (StringUtils.hasText(iswId)) {
                user = iswId;
            }
            String uri = request.getRequestURI();
            if (StringUtils.hasText(request.getQueryString())) {
                uri = uri + "?" + request.getQueryString();
            }
            StringBuilder builder = new StringBuilder();
            builder
                    .append(request.getMethod())
                    .append(" ")
                    .append(uri)
                    .append("\n")
                    .append(getHeaders(request))
                    .append("\n");
            if (StringUtils.hasText(reqBody)) {
                builder
                        .append(reqBody)
                        .append("\n");
            }
            if (StringUtils.hasText(resBody)) {
                builder
                        .append(HttpStatusCode.valueOf(response.getStatus()))
                        .append("\n")
                        .append(resBody);
            }
            log.info("[{}] {}", user, PII.mask(builder.toString()));
        }
    }

    private String getRequestBody(RequestWrapper request) throws JsonProcessingException {
        String body = new String(request.toByteArray());
        if (StringUtils.hasText(body) && APPLICATION_JSON.contains(request.getContentType())) {
            JsonNode jsonObject = PII.maskJSONValue(OBJECT_MAPPER.readTree(body), "authData", MASK);
            PII.maskJSONValue(jsonObject, "otp", MASK);
            return jsonObject.toPrettyString();
        }
        if (StringUtils.hasText(body) && request.getContentType().contains(MULTIPART_FORM_DATA)) {
            body = "body: [BINARY_FILE_BODY]";
        }
        return body;
    }

    private String getResponseBody(ResponseWrapper response) throws UnsupportedEncodingException, JsonProcessingException {
        String body = new String(response.toByteArray(), response.getCharacterEncoding());
        if (StringUtils.hasText(body) && APPLICATION_JSON.contains(response.getContentType())) {
            JsonNode node = OBJECT_MAPPER.readTree(body);
            return node.toPrettyString();
        }
        return body;
    }

    private static String getHeaders(@NonNull HttpServletRequest request) {
        Enumeration<String> enumeration = request.getHeaderNames();
        StringBuilder builder = new StringBuilder();
        while (enumeration.hasMoreElements()) {
            var e = enumeration.nextElement();
            if ("Authorization".equalsIgnoreCase(e)) {
                builder.append(e).append(": ").append(MASK)
                        .append("\n");
            } else if ("Cookie".equalsIgnoreCase(e)) {
                builder.append(e).append(": ").append(MASK)
                        .append("\n");
            } else {
                builder.append(e).append(": ").append(request.getHeader(e))
                        .append("\n");
            }
        }
        return builder.toString();
    }
}
