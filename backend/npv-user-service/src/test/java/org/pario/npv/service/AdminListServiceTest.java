package org.pario.npv.service;

import org.junit.jupiter.api.Test;
import org.pario.npv.repo.Users;
import org.pario.npv.repo.AdminUsers;
import org.pario.npv.client.auth.AccessClient;
import org.pario.npv.client.notification.NotificationClient;
import org.pario.npv.model.enums.Role;
import org.pario.npv.model.User;
import java.util.List;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class AdminListServiceTest {
    final Users users = mock(Users.class);
    final AdminUsers admins = mock(AdminUsers.class);
    final UserService service = new UserService(users, admins, mock(AccessClient.class), mock(NotificationClient.class));

    @Test void searchEscapesWildcardsAndKeepsServerTotalAcrossPages() {
        when(users.search("%a!_!%!!%", false, null, 10, 20L))
                .thenReturn(List.of(User.builder().id(42L).build()));
        when(users.countSearch("%a!_!%!!%", false, null)).thenReturn(31L);
        var page = service.getAllUsers(2, 10, " A_%! ", false, null).getBody();
        assertNotNull(page);
        assertEquals(31, page.getTotalElements());
        assertEquals(4, page.getTotalPages());
        assertEquals(42L, page.getContent().get(0).getId());
        verify(users).search("%a!_!%!!%", false, null, 10, 20L);
    }

    @Test void roleFilterAndBlankSearchUseTheSamePredicatesForCount() {
        when(admins.search(null, null, "SUPER_ADMIN", 5, 0L)).thenReturn(List.of());
        service.getAllAdminUsers(0, 5, "  ", null, Role.SUPER_ADMIN);
        verify(admins).search(null, null, "SUPER_ADMIN", 5, 0L);
        verify(admins).countSearch(null, null, "SUPER_ADMIN");
        verifyNoInteractions(users);
    }

    @Test void invalidPageNeverReachesDatabase() {
        assertThrows(IllegalArgumentException.class, () -> service.getAllUsers(-1, 10, null, null, null));
        verifyNoInteractions(users);
    }
}
