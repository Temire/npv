package org.pario.npv.api.error.advice;

import org.junit.jupiter.api.Test;
import org.pario.npv.exception.ItemNotFoundException;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The status a client actually receives for the service's own exceptions.
 *
 * <p>These were answering 500 before, which made a record that simply is not there
 * indistinguishable from the service breaking — for the customer screens and for monitoring
 * alike.
 */
class ApiAdviceStatusTest {

    private final ApiAdvice advice = new ApiAdvice();

    @Test
    void aRecordThatDoesNotExistIsNotFoundRatherThanAServerFault() {
        var response = advice.handleItemNotFoundException(
                new ItemNotFoundException("No certificate of submission has been issued for that property"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("404", response.getBody().getResponseCode());
    }

    @Test
    void theReasonReachesTheClientSoTheScreenCanSayWhatIsMissing() {
        var response = advice.handleItemNotFoundException(new ItemNotFoundException("No asset found with that id!!"));

        assertTrue(response.getBody().getErrors().stream()
                        .anyMatch(error -> "No asset found with that id!!".equals(error.getMessage())),
                "the not-found reason must be carried to the client");
    }
}
