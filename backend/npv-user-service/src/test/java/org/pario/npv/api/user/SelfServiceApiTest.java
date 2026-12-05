package org.pario.npv.api.user;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.pario.npv.config.SecurityConfig;
import org.pario.npv.config.security.JwtAuthenticationFilter;
import org.pario.npv.config.security.JwtService;
import org.pario.npv.service.PasswordService;
import org.pario.npv.repo.AdminUsers;
import org.pario.npv.model.AdminUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest({PasswordApi.class,AdminProfileApi.class})
@Import({SecurityConfig.class,JwtAuthenticationFilter.class})
class SelfServiceApiTest {
 @Autowired MockMvc mvc;
 @MockBean PasswordService service;
 @MockBean AdminUsers admins;
 @MockBean JwtService jwt;
 @BeforeEach void tokens() {
  when(jwt.extractUsername("customer")).thenReturn("customer@example.com");
  when(jwt.extractUsername("admin")).thenReturn("admin@example.com");
  when(jwt.isTokenValid(anyString())).thenReturn(true);
  when(jwt.extractRoles("customer")).thenReturn(List.of("ROLE_USER"));
  when(jwt.extractRoles("admin")).thenReturn(List.of("ROLE_ADMIN"));
 }
 @Test void anonymousCannotChangePassword() throws Exception {
  mvc.perform(put("/api/v1/user/password").contentType("application/json").content("{}"))
   .andExpect(status().isForbidden()); verifyNoInteractions(service);
 }
 @Test void customerCannotChangeAdminProfile() throws Exception {
  mvc.perform(put("/api/v1/user/admin/profile").header("Authorization","Bearer customer").contentType("application/json").content("{}"))
   .andExpect(status().isForbidden()); verifyNoInteractions(admins);
 }
 @Test void passwordBelongsToTokenSubject() throws Exception {
  mvc.perform(put("/api/v1/user/password").header("Authorization","Bearer customer").contentType("application/json")
   .content("{\"currentPassword\":\"old-password\",\"newPassword\":\"new-password\",\"email\":\"victim@example.com\"}"))
   .andExpect(status().isNoContent());
  verify(service).change("customer@example.com",false,new PasswordApi.PasswordChange("old-password","new-password"));
 }
 @Test void shortPasswordRejected() throws Exception {
  mvc.perform(put("/api/v1/user/password").header("Authorization","Bearer customer").contentType("application/json")
   .content("{\"currentPassword\":\"old-password\",\"newPassword\":\"short\"}"))
   .andExpect(status().isBadRequest()); verifyNoInteractions(service);
 }
 @Test void profileCannotChangeIdentityOrRole() throws Exception {
  when(admins.findByEmail("admin@example.com")).thenReturn(Optional.of(AdminUser.builder().id(7L).email("admin@example.com").active(true).build()));
  when(admins.save(any())).thenAnswer(i->i.getArgument(0));
  mvc.perform(put("/api/v1/user/admin/profile").header("Authorization","Bearer admin").contentType("application/json")
   .content("{\"firstName\":\"New\",\"lastName\":\"Name\",\"phone\":\"+234123456789\",\"email\":\"victim@example.com\",\"id\":99}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(7)).andExpect(jsonPath("$.email").value("admin@example.com"));
  verify(admins).save(argThat(a->a.getFirstName().equals("New")&&a.isActive()));
 }
}
