package org.pario.npv.api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.pario.npv.repo.OneTimePasscodes;
import org.pario.npv.service.EmailNotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Covers the contract the platform services call: the existing multi-channel
 * {@code /send}, plus {@code /send-email}, {@code /send-otp} and
 * {@code /verify-otp}, which npv-user-service binds to.
 */
@SpringBootTest
@AutoConfigureMockMvc
class NotificationApiTest {

    private static final Pattern CODE = Pattern.compile("<strong>(\\d{6})</strong>");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private OneTimePasscodes passcodes;

    @MockitoBean
    private EmailNotificationService emailService;

    @BeforeEach
    void clear() {
        passcodes.deleteAll();
        reset(emailService);
    }

    @Test
    void sendDispatchesEmailChannel() throws Exception {
        mockMvc.perform(post("/api/v1/notifications/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"recipientEmail":"owner@example.com","emailSubject":"Property Upload Update!",
                                 "emailMessage":"<html><body><p>Approved</p></body></html>"}"""))
                .andExpect(status().isOk());

        verify(emailService).send("owner@example.com", "Property Upload Update!",
                "<html><body><p>Approved</p></body></html>");
    }

    @Test
    void sendRejectsRequestWithNoChannel() throws Exception {
        mockMvc.perform(post("/api/v1/notifications/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sendEmailAcceptsTheUserServiceContract() throws Exception {
        mockMvc.perform(post("/api/v1/notifications/send-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"toEmail":"owner@example.com","subject":"Welcome to Nigeria Property Vault!",
                                 "message":"<html><body><p>Dear Ada</p></body></html>"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Email sent"));

        verify(emailService).send("owner@example.com", "Welcome to Nigeria Property Vault!",
                "<html><body><p>Dear Ada</p></body></html>");
    }

    @Test
    void sendEmailRejectsAnInvalidRecipient() throws Exception {
        mockMvc.perform(post("/api/v1/notifications/send-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"toEmail":"not-an-email","subject":"Hi","message":"Body"}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sendOtpThenVerifyOtpCompletesTheWorkflow() throws Exception {
        mockMvc.perform(post("/api/v1/notifications/send-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"owner@example.com","purpose":"PASSWORD_RESET"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Verification code sent"))
                .andExpect(jsonPath("$.expiresInSeconds").value(600))
                .andExpect(jsonPath("$.resendAfterSeconds").value(60));

        var body = ArgumentCaptor.forClass(String.class);
        verify(emailService).send(eq("owner@example.com"), any(), body.capture());
        var matcher = CODE.matcher(body.getValue());
        assertThat(matcher.find()).isTrue();
        var code = matcher.group(1);

        mockMvc.perform(post("/api/v1/notifications/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"owner@example.com","otp":"%s","purpose":"PASSWORD_RESET"}"""
                                .formatted(code)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Verification successful"));
    }

    @Test
    void verifyOtpRejectsAWrongCodeWithoutLeakingWhy() throws Exception {
        mockMvc.perform(post("/api/v1/notifications/send-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"owner@example.com","purpose":"PASSWORD_RESET"}"""))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/notifications/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"owner@example.com","otp":"999999","purpose":"PASSWORD_RESET"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.responseMessage")
                        .value("The verification code is invalid or has expired. Request a new code."));

        mockMvc.perform(post("/api/v1/notifications/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"nobody@example.com","otp":"999999","purpose":"PASSWORD_RESET"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.responseMessage")
                        .value("The verification code is invalid or has expired. Request a new code."));
    }

    @Test
    void otpEndpointsRejectAnInvalidEmail() throws Exception {
        mockMvc.perform(post("/api/v1/notifications/send-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/notifications/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"\",\"otp\":\"123456\"}"))
                .andExpect(status().isBadRequest());
    }
}
