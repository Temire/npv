package org.pario.npv.model;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class UserPayloadTest {
    @Test void passwordRemainsAvailableForAuthenticationButNeverInJson() throws Exception {
        var user = new User().setEmail("test@example.com").setPassword("test-only-hash");
        var role = new Role();
        role.setName(org.pario.npv.model.RoleEnum.USER);
        user.setRole(role);
        assertEquals("test-only-hash", user.getPassword());
        assertFalse(new ObjectMapper().valueToTree(user).has("password"));
    }
}
