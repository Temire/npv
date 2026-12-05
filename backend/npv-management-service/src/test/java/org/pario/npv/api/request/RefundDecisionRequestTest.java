package org.pario.npv.api.request;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RefundDecisionRequestTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void acceptsTheObjectPayloadSentByTheAdminUi() throws Exception {
        assertEquals("Approved offline", mapper.readValue(
                "{\"note\":\"Approved offline\"}", RefundDecisionRequest.class).getNote());
    }

    @Test
    void acceptsAnOmittedOptionalNote() throws Exception {
        assertNull(mapper.readValue("{}", RefundDecisionRequest.class).getNote());
    }

    @Test
    void rejectsAScalarInsteadOfTheRequestObject() {
        assertThrows(com.fasterxml.jackson.core.JsonProcessingException.class,
                () -> mapper.readValue("\"Approved offline\"", RefundDecisionRequest.class));
    }
}
