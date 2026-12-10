package org.pario.npv.model;

import jakarta.persistence.ManyToOne;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserRoleMappingTest {
    @Test void deletingAUserNeverCascadesToItsSharedRole() throws Exception {
        ManyToOne mapping = User.class.getDeclaredField("role").getAnnotation(ManyToOne.class);
        assertNotNull(mapping);
        assertEquals(0, mapping.cascade().length, "User.role must not cascade; roles are shared by many users");
    }
}
