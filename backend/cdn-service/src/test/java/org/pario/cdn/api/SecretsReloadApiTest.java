package org.pario.cdn.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.pario.cdn.config.ReloadableSecrets;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Guards who may ask this service to re-read its secrets.
 *
 * <p>The endpoint is unauthenticated by design - it exists so an operator can
 * finish a rotation on the host without a restart - so these tests are the
 * access control. The case that matters most is the proxied one: this service is
 * reachable through the api-gateway and, on the deployed host, through nginx,
 * and a proxy connects over loopback on behalf of whoever is on the internet.
 */
class SecretsReloadApiTest {

  private static final String PROPERTY = "app.cdn.link-signing-secret";
  private static final String FIRST = "first-signing-key-at-least-32-characters";
  private static final String SECOND = "second-signing-key-at-least-32-characters";

  private ReloadableSecrets rotatedHolder(Path dir) throws Exception {
    Files.write(dir.resolve(PROPERTY), SECOND.getBytes(StandardCharsets.UTF_8));
    return new ReloadableSecrets(new MockEnvironment().withProperty(PROPERTY, FIRST), dir.toString(), 600);
  }

  private MockHttpServletRequest localRequest() {
    MockHttpServletRequest request = new MockHttpServletRequest("POST", "/internal/secrets/reload");
    request.setRemoteAddr("127.0.0.1");
    return request;
  }

  @Test void reloadsForALocalOperatorCallAndReportsWhatChanged(@TempDir Path dir) throws Exception {
    SecretsReloadApi api = new SecretsReloadApi(rotatedHolder(dir), "");

    ResponseEntity<Map<String, Object>> response = api.reload(localRequest());

    assertEquals(200, response.getStatusCode().value());
    assertEquals("reloaded", response.getBody().get("status"));
    assertEquals(Boolean.TRUE, response.getBody().get("applied"));
    assertEquals(600L, response.getBody().get("graceSeconds"));
    String rendered = response.getBody().toString();
    assertFalse(rendered.contains(FIRST), "the response must not carry the retired secret");
    assertFalse(rendered.contains(SECOND), "the response must not carry the new secret");
  }

  @Test void refusesACallerThatIsNotOnThisHost(@TempDir Path dir) throws Exception {
    SecretsReloadApi api = new SecretsReloadApi(rotatedHolder(dir), "");
    MockHttpServletRequest remote = localRequest();
    remote.setRemoteAddr("203.0.113.9");

    // 404, not 403: the endpoint must not confirm it exists to a scan.
    assertEquals(404, api.reload(remote).getStatusCode().value());
  }

  @Test void refusesAProxiedRequestEvenThoughItsSocketLooksLocal(@TempDir Path dir) throws Exception {
    // The gateway route Path=/file/** rewrites to the service root, and nginx
    // fronts these services on the deployed host, so without this check a
    // request from the internet could reload secrets by passing through a proxy
    // that happens to run on the same machine.
    for (String header : SecretsReloadApi.PROXY_HEADERS) {
      SecretsReloadApi api = new SecretsReloadApi(rotatedHolder(dir), "");
      MockHttpServletRequest proxied = localRequest();
      proxied.addHeader(header, "198.51.100.7");

      assertEquals(404, api.reload(proxied).getStatusCode().value(),
          header + " marks a proxied request, which is not a local operator action");
    }
  }

  @Test void requiresTheConfiguredTokenWhenOneIsSet(@TempDir Path dir) throws Exception {
    String token = "operator-reload-token-value";
    SecretsReloadApi api = new SecretsReloadApi(rotatedHolder(dir), token);

    assertEquals(404, api.reload(localRequest()).getStatusCode().value(), "no token presented");

    MockHttpServletRequest wrong = localRequest();
    wrong.addHeader(SecretsReloadApi.TOKEN_HEADER, "operator-reload-token-valuf");
    assertEquals(404, api.reload(wrong).getStatusCode().value(), "wrong token");

    MockHttpServletRequest right = localRequest();
    right.addHeader(SecretsReloadApi.TOKEN_HEADER, token);
    assertEquals(200, api.reload(right).getStatusCode().value());
  }

  @Test void reportsARejectedReloadAsAFailureRatherThanSuccess(@TempDir Path dir) {
    // Nothing materialized: the service keeps running on its previous secret,
    // and the operator must see that the rotation did not take effect.
    ReloadableSecrets secrets =
        new ReloadableSecrets(new MockEnvironment().withProperty(PROPERTY, FIRST), dir.toString(), 600);
    SecretsReloadApi api = new SecretsReloadApi(secrets, "");

    ResponseEntity<Map<String, Object>> response = api.reload(localRequest());

    assertEquals(422, response.getStatusCode().value());
    assertEquals("rejected", response.getBody().get("status"));
    assertEquals(Boolean.FALSE, response.getBody().get("applied"));
  }
}
