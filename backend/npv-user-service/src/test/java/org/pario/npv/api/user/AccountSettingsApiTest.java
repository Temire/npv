package org.pario.npv.api.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.pario.npv.config.SecurityConfig;
import org.pario.npv.config.security.JwtAuthenticationFilter;
import org.pario.npv.config.security.JwtService;
import org.pario.npv.service.AccountSettingsService;
import org.pario.npv.service.AccountSettingsService.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.util.List;

@WebMvcTest(AccountSettingsApi.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class AccountSettingsApiTest {
 @Autowired MockMvc mvc;
 @MockBean AccountSettingsService service;
 @MockBean JwtService jwt;
 @BeforeEach void tokens() {
  when(jwt.extractUsername("customer")).thenReturn("customer@example.com");
  when(jwt.extractUsername("admin")).thenReturn("admin@example.com");
  when(jwt.isTokenValid(anyString())).thenReturn(true);
  when(jwt.extractRoles("customer")).thenReturn(List.of("ROLE_USER"));
  when(jwt.extractRoles("admin")).thenReturn(List.of("ROLE_SUPER_ADMIN"));
 }
 @Test void anonymousCannotReadPreferences() throws Exception {
  mvc.perform(get("/api/v1/user/preferences")).andExpect(status().isForbidden());
  verifyNoInteractions(service);
 }
 @Test void customerCannotChangeSupportDestination() throws Exception {
  mvc.perform(put("/api/v1/user/support/settings").header("Authorization", "Bearer customer")
   .contentType("application/json").content("{\"email\":\"other@example.com\"}"))
   .andExpect(status().isForbidden());
  verifyNoInteractions(service);
 }
 @Test void superAdminCanChangeSupportDestination() throws Exception {
  mvc.perform(put("/api/v1/user/support/settings").header("Authorization", "Bearer admin")
   .contentType("application/json").content("{\"email\":\"support@pario.ng\"}"))
   .andExpect(status().isOk());
  verify(service).updateSupportSettings(new SupportSettings("support@pario.ng"));
 }
 @Test void preferencesBelongToTokenSubject() throws Exception {
  mvc.perform(put("/api/v1/user/preferences").header("Authorization", "Bearer customer")
   .contentType("application/json").content("{\"news\":true,\"research\":false,\"reminders\":false,\"propertyClicks\":false,\"activities\":true,\"userEmail\":\"someone@example.com\"}"))
   .andExpect(status().isOk());
  verify(service).updatePreferences("customer@example.com", new Preferences(true,false,false,false,true));
 }
 @Test void blankSupportMessageRejected() throws Exception {
  mvc.perform(post("/api/v1/user/support/messages").header("Authorization", "Bearer customer")
   .contentType("application/json").content("{\"name\":\"Customer\",\"email\":\"customer@example.com\",\"message\":\"   \"}"))
   .andExpect(status().isBadRequest());
  verifyNoInteractions(service);
 }
 @Test void missingPreferencesRejected() throws Exception {
  mvc.perform(put("/api/v1/user/preferences").header("Authorization", "Bearer customer")
   .contentType("application/json").content("{}"))
   .andExpect(status().isBadRequest());
  verifyNoInteractions(service);
 }
}
