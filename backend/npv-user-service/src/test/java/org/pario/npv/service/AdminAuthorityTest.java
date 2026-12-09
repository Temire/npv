package org.pario.npv.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.pario.npv.api.user.request.BasicInfoRequest;
import org.pario.npv.api.user.request.ManageUserRequest;
import org.pario.npv.client.auth.AccessClient;
import org.pario.npv.client.auth.request.CreateUserRequest;
import org.pario.npv.exception.UserUnauthorizedException;
import org.pario.npv.model.User;
import org.pario.npv.model.enums.Role;
import org.pario.npv.repo.AdminUsers;
import org.pario.npv.repo.Users;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** PAR-1: admin accounts must get administrator tokens, and admin calls must carry the caller's token. */
class AdminAuthorityTest {
    final Users users = mock(Users.class);
    final AdminUsers admins = mock(AdminUsers.class);
    final AccessClient access = mock(AccessClient.class);
    final UserService service = new UserService(users, admins, access, null);
    static final String TOKEN = "Bearer synthetic-super-admin-token";

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private BasicInfoRequest admin(Role role) {
        return BasicInfoRequest.builder().firstName("Ada").lastName("Obi").phone("2340000000001")
                .email("staff@example.com").password("synthetic-password").role(role).build();
    }

    @Test
    void staffRoleBecomesAdminLoginCreatedWithCallersToken() {
        when(admins.save(any())).thenAnswer(i -> ((org.pario.npv.model.AdminUser) i.getArgument(0)).toBuilder().id(1L).build());
        service.addAdmin(admin(Role.ADMIN_USER_MGT), TOKEN);
        verify(access).createAdministrator(argThat((CreateUserRequest r) -> "ADMIN".equals(r.getRole())
                && "staff@example.com".equals(r.getEmail())), eq(TOKEN));
        verify(access, never()).createUser(any());
    }

    @Test
    void superAdminRoleIsPreserved() {
        when(admins.save(any())).thenAnswer(i -> ((org.pario.npv.model.AdminUser) i.getArgument(0)).toBuilder().id(1L).build());
        service.addAdmin(admin(Role.SUPER_ADMIN), TOKEN);
        verify(access).createAdministrator(argThat((CreateUserRequest r) -> "SUPER_ADMIN".equals(r.getRole())), eq(TOKEN));
    }

    @Test
    void activationChangeForwardsTheAdminsToken() {
        when(users.findById(7L)).thenReturn(Optional.of(User.builder().id(7L).email("c@example.com").active(true).build()));
        service.manage(new ManageUserRequest(7L, false), TOKEN);
        verify(access).manage(argThat(r -> "c@example.com".equals(r.getEmail())), eq(TOKEN));
    }

    @Test
    void anotherCustomersProfileIsForbiddenNotUnauthenticated() {
        when(users.findById(7L)).thenReturn(Optional.of(User.builder().id(7L).email("owner@example.com").build()));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "other@example.com", null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        assertThrows(AccessDeniedException.class, () -> service.getUser(7L));
    }

    @Test
    void ownerMayReadOwnProfile() {
        when(users.findById(7L)).thenReturn(Optional.of(User.builder().id(7L).email("owner@example.com").build()));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "Owner@Example.com", null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        assertEquals(7L, service.getUser(7L).getBody().getId());
    }

    @Test
    void anonymousCallerIsUnauthenticated() {
        when(users.findById(7L)).thenReturn(Optional.of(User.builder().id(7L).email("owner@example.com").build()));
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anonymousUser", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));
        assertThrows(UserUnauthorizedException.class, () -> service.getUser(7L));
    }
}
