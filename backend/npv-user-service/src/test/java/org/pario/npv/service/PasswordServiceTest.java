package org.pario.npv.service;
import org.junit.jupiter.api.Test;
import org.pario.npv.api.user.PasswordApi.PasswordChange;
import org.pario.npv.client.auth.AccessClient;
import org.pario.npv.client.auth.request.PasswordUpdate;
import org.pario.npv.client.auth.response.AuthResponse;
import org.pario.npv.model.User;
import org.pario.npv.model.AdminUser;
import org.pario.npv.repo.Users;
import org.pario.npv.repo.AdminUsers;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class PasswordServiceTest {
 final Users users=mock(Users.class); final AdminUsers admins=mock(AdminUsers.class);
 final AccessClient access=mock(AccessClient.class);
 final PasswordService service=new PasswordService(users,admins,access);
 final PasswordChange request=new PasswordChange("old-password", "new-password");
 @Test void customerChangesAuthoritativeAndLocalPasswords() {
  when(users.findByEmail("user@example.com")).thenReturn(Optional.of(User.builder().email("user@example.com").build()));
  when(access.authenticate(any())).thenReturn(AuthResponse.builder().token("synthetic-proof").build());
  service.change("user@example.com",false,request);
  verify(access).authenticate(argThat(r -> r.getEmail().equals("user@example.com") && r.getPassword().equals("old-password")));
  verify(access).updatePassword(new PasswordUpdate("user@example.com","new-password"),"Bearer synthetic-proof");
  verify(users).save(argThat(u -> new BCryptPasswordEncoder().matches("new-password",u.getPassword())));
  verifyNoInteractions(admins);
 }
 @Test void incorrectCurrentPasswordNeverWrites() {
  when(users.findByEmail(anyString())).thenReturn(Optional.of(User.builder().build()));
  when(access.authenticate(any())).thenThrow(new IllegalArgumentException("Invalid credentials"));
  assertThrows(IllegalArgumentException.class,()->service.change("user@example.com",false,request));
  verify(users,never()).save(any()); verify(access,never()).updatePassword(any(),any());
 }
 @Test void failedRemoteUpdateNeverChangesLocalPassword() {
  when(users.findByEmail(anyString())).thenReturn(Optional.of(User.builder().build()));
  when(access.authenticate(any())).thenReturn(AuthResponse.builder().token("synthetic-proof").build());
  when(access.updatePassword(any(),any())).thenThrow(new IllegalStateException("Unavailable"));
  assertThrows(IllegalStateException.class,()->service.change("user@example.com",false,request));
  verify(users,never()).save(any());
 }
 @Test void adminUsesAdminRepository() {
  when(admins.findByEmail(anyString())).thenReturn(Optional.of(AdminUser.builder().email("admin@example.com").build()));
  when(access.authenticate(any())).thenReturn(AuthResponse.builder().token("synthetic-proof").build());
  service.change("admin@example.com",true,request);
  verify(admins).save(argThat(u -> new BCryptPasswordEncoder().matches("new-password",u.getPassword())));
  verifyNoInteractions(users);
 }
 @Test void samePasswordAndOversizeUtf8RejectedBeforeRequests() {
  assertThrows(IllegalArgumentException.class,()->service.change("user@example.com",false,new PasswordChange("same","same")));
  assertThrows(IllegalArgumentException.class,()->service.change("user@example.com",false,new PasswordChange("old","\u00e9".repeat(40))));
  verifyNoInteractions(users,admins,access);
 }
}
