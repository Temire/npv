package org.pario.npv.config;

import org.junit.jupiter.api.Test;
import org.pario.npv.client.auth.AccessClient;
import org.pario.npv.client.auth.request.CreateUserRequest;
import org.pario.npv.client.auth.request.ManageRequest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Pins the authorization-server URLs and the forwarded administrator token. */
class AccessClientPathTest {
    static final String BASE = "http://npv-authorization-server:8590";

    private AccessClient client(RestClient.Builder builder) {
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(builder.build())).build()
                .createClient(AccessClient.class);
    }

    @Test
    void signupStaysUnderAuthAndAdminsIsAtTheRoot() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(BASE + "/auth/signup")).andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"email\":\"c@example.com\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/admins")).andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer t"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/auth/manage")).andExpect(header("Authorization", "Bearer t"))
                .andRespond(withSuccess());

        AccessClient access = client(builder);
        access.createUser(CreateUserRequest.builder().email("c@example.com").password("p").fullName("C").build());
        access.createAdministrator(CreateUserRequest.builder().email("s@example.com").password("p").fullName("S")
                .role("ADMIN").build(), "Bearer t");
        access.manage(ManageRequest.builder().email("c@example.com").activeStatus(false).build(), "Bearer t");
        server.verify();
    }
}
