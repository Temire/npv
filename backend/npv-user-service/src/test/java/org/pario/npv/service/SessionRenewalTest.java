package org.pario.npv.service;

import org.junit.jupiter.api.Test;
import org.pario.npv.api.user.UserApi;
import org.pario.npv.api.user.request.RefreshSessionRequest;
import org.pario.npv.api.error.advice.ApiAdvice;
import org.pario.npv.client.auth.AccessClient;
import org.pario.npv.client.auth.response.AuthResponse;
import org.pario.npv.exception.ApplicationException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.ResourceAccessException;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SessionRenewalTest {
    private final AccessClient auth = mock(AccessClient.class);
    private final UserService service = new UserService(null, null, auth, null);

    private org.springframework.test.web.servlet.MockMvc mvc() {
        var api = new UserApi();
        ReflectionTestUtils.setField(api, "userService", service);
        return MockMvcBuilders.standaloneSetup(api).setControllerAdvice(new ApiAdvice()).build();
    }
    @Test void renewalEndpointReturnsPolicyAndForwardsToken() throws Exception {
        when(auth.refreshSession(any())).thenReturn(AuthResponse.builder().token("renewed").expiresIn(900000)
                .sessionExpiresAt(123456789).idleTimeoutMs(1800000).rememberMe(false).build());
        mvc().perform(post("/api/v1/user/session/refresh").contentType("application/json").content("{\"token\":\"expired\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.jwt.token").value("renewed"))
                .andExpect(jsonPath("$.jwt.sessionExpiresAt").value(123456789))
                .andExpect(jsonPath("$.jwt.idleTimeoutMs").value(1800000));
        verify(auth).refreshSession(argThat(r -> r.getToken().equals("expired")));
    }
    @Test void realClientApplicationExceptionMapsToUnauthorized() throws Exception {
        when(auth.refreshSession(any())).thenThrow(new ApplicationException("Ended", "401", 401));
        mvc().perform(post("/api/v1/user/session/refresh").contentType("application/json").content("{\"token\":\"expired\"}"))
                .andExpect(status().isUnauthorized());
    }
    @Test void upstreamFailureIsRetryableRatherThanSigningUserOut() throws Exception {
        when(auth.refreshSession(any())).thenThrow(new ApplicationException("Unavailable", "503", 503));
        mvc().perform(post("/api/v1/user/session/refresh").contentType("application/json").content("{\"token\":\"expired\"}"))
                .andExpect(status().isServiceUnavailable());
    }
    @Test void connectionFailureIsRetryable() throws Exception {
        when(auth.refreshSession(any())).thenThrow(new ResourceAccessException("Connection refused"));
        mvc().perform(post("/api/v1/user/session/refresh").contentType("application/json").content("{\"token\":\"expired\"}"))
                .andExpect(status().isServiceUnavailable());
    }
    @Test void emptyTokenIsRejectedBeforeCallingAuth() throws Exception {
        mvc().perform(post("/api/v1/user/session/refresh").contentType("application/json").content("{\"token\":\"\"}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(auth);
    }
}
