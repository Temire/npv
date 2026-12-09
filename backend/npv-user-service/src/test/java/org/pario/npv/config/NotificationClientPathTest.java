package org.pario.npv.config;

import org.junit.jupiter.api.Test;
import org.pario.npv.client.notification.NotificationClient;
import org.pario.npv.client.notification.request.EMail;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * The notification service serves its endpoints under {@code /api/v1/notifications}.
 * With a base URL that carried that path, the leading-slash method paths replaced it,
 * so every welcome email was posted to {@code /send-email} and failed with 500.
 */
class NotificationClientPathTest {

    @Test
    void emailIsPostedUnderTheNotificationsPrefix() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://npv-notification-service:8596");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://npv-notification-service:8596/api/v1/notifications/send-email"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"message\":\"Email sent\"}", MediaType.APPLICATION_JSON));

        NotificationClient client = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(builder.build()))
                .build()
                .createClient(NotificationClient.class);
        client.email(EMail.builder().toEmail("a@example.test").subject("s").message("m").build());

        server.verify();
    }
}
