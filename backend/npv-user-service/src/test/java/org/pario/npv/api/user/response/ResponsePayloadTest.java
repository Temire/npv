package org.pario.npv.api.user.response;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.pario.npv.model.User;
import org.pario.npv.model.AdminUser;
import org.pario.npv.model.AuthJwt;
import org.pario.npv.model.enums.RegistrationStatus;
import java.util.Set;
import java.util.HashSet;
import static org.junit.jupiter.api.Assertions.*;

class ResponsePayloadTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test void loginKeepsSessionIdentityAndTokenWithoutRepeatingProfile() throws Exception {
        User user = User.builder().id(7L).firstName("Test").lastName("User")
                .email("test@example.com").password("test-only-hash").active(true)
                .registrationStatus(RegistrationStatus.STEP_2).addressLine1("Private address").build();
        var response = LoginResponse.builder().user(SessionUser.of(user))
                .jwt(AuthJwt.builder().token("test-token").expiresIn(1000L).build()).build();
        var json = mapper.readTree(mapper.writeValueAsBytes(response));
        Set<String> fields = new HashSet<>();
        json.get("user").fieldNames().forEachRemaining(fields::add);
        assertEquals(Set.of("id", "fullName", "email", "registrationStatus", "active"), fields);
        assertEquals(7, json.at("/user/id").asLong());
        assertTrue(json.at("/user/active").asBoolean());
        assertEquals("STEP_2", json.at("/user/registrationStatus").asText());
        assertEquals("test-token", json.at("/jwt/token").asText());
        assertFalse(json.toString().contains("Private address"));
        int before = mapper.writeValueAsBytes(java.util.Map.of("user", AuthUser.of(user), "jwt", response.getJwt())).length;
        int after = mapper.writeValueAsBytes(response).length;
        assertTrue(after < before);
        System.out.printf("Synthetic login JSON bytes: %d -> %d%n", before, after);
    }

    @Test void profilesNeverSerializePasswordHashes() throws Exception {
        var customer = mapper.valueToTree(User.builder().id(7L).password("test-only-hash").build());
        var admin = mapper.valueToTree(AdminUser.builder().id(8L).password("test-only-hash").build());
        assertFalse(customer.has("password"));
        assertFalse(admin.has("password"));
    }

    @Test void registrationKeepsNavigationFieldsAndOmitsAbsentNextStep() throws Exception {
        var response = RegistrationStepResponse.builder().userId(7L)
                .step(RegistrationStatus.COMPLETED).build();
        var json = mapper.valueToTree(response);
        assertEquals(2, json.size());
        assertEquals(7, json.get("userId").asLong());
        assertEquals("COMPLETED", json.get("step").asText());
        int before = mapper.writeValueAsBytes(java.util.Map.of("userId", 7, "step", "COMPLETED", "updatedDate", "2026-11-30T00:00:00Z")).length;
        int after = mapper.writeValueAsBytes(response).length;
        assertTrue(after < before);
        System.out.printf("Synthetic registration JSON bytes: %d -> %d%n", before, after);
    }
}
