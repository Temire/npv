package org.pario.npv.api;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.pario.npv.config.ReloadableSecrets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Tells this service to re-read its secrets after the provider has written new
 * ones, so a rotation does not need a restart.
 *
 * <p>This is the provider-neutral stand-in for Spring Cloud's
 * {@code /actuator/refresh}, which is not available here because the Spring
 * Cloud Vault client was removed as provider lock-in. It is a plain controller
 * rather than an actuator endpoint on purpose: adding the actuator starter to
 * the services that currently have none would expose a whole family of
 * endpoints to obtain one, and the project's own audit already flags
 * unauthenticated actuator health detail as a finding. One endpoint that does
 * one thing is the smaller change and the smaller attack surface.
 *
 * <p><b>Access control, and why loopback alone is not enough.</b> Rotation is an
 * operator action taken on the host, at the same moment the provider's
 * materializer runs, so the call legitimately comes from loopback and anything
 * else is refused. But "the socket says loopback" does not mean "the caller is
 * on this host": this service sits behind the api-gateway, whose route
 * {@code Path=/file/**} rewrites straight to this service's root, so
 * {@code /file/internal/secrets/reload} arriving from the internet would reach
 * here over loopback from the gateway process. Both gates are therefore
 * applied:
 *
 * <ul>
 *   <li>the connection's own remote address must be a loopback address, read
 *       from the socket and never from a header; and
 *   <li>the request must carry no proxy header at all. A direct operator call
 *       sends none; a request that passed through the gateway or nginx arrives
 *       with at least one, and a caller cannot remove what the proxy adds.
 *       Presence is therefore treated as proof the request is not a local
 *       operator action. Caller-supplied values are never trusted as identity -
 *       only their presence is used, and only to refuse.
 * </ul>
 *
 * <p>Optionally a shared value may be required as well, through
 * {@code app.secrets.reload-token}: when set - normally by letting the provider
 * materialize it alongside the other secrets - the request must also present it
 * in {@code X-Npv-Secrets-Reload}. It is compared in constant time. This is off
 * by default so that nothing has to be generated to adopt reloading, and is the
 * gate to turn on where a same-host proxy is in play.
 *
 * <p>Note that SecurityConfig permits this path. That is deliberate and is why
 * the checks above live in this class: a rotation happens when an operator runs
 * the materializer on the host, and there is no user bearer token at that
 * moment to authenticate with.
 *
 * <p>Every refusal is a 404, identical to an unmapped path, so the endpoint does
 * not announce itself to a scan.
 *
 * <p>The response names properties and says whether each changed. It never
 * contains a secret value.
 */
@RestController
@RequestMapping("/internal/secrets")
public class SecretsReloadApi {

  /**
   * Headers that only appear when something proxied the request. Any one of them
   * means the socket's loopback address belongs to the proxy, not to the caller.
   */
  static final List<String> PROXY_HEADERS = List.of(
      "X-Forwarded-For", "X-Forwarded-Host", "X-Forwarded-Proto", "X-Forwarded-Port",
      "Forwarded", "X-Real-IP", "Via");

  static final String TOKEN_HEADER = "X-Npv-Secrets-Reload";

  private final ReloadableSecrets secrets;
  private final String requiredToken;

  public SecretsReloadApi(ReloadableSecrets secrets,
      @Value("${app.secrets.reload-token:}") String requiredToken) {
    this.secrets = secrets;
    this.requiredToken = requiredToken == null ? "" : requiredToken;
  }

  @PostMapping("/reload")
  public ResponseEntity<Map<String, Object>> reload(HttpServletRequest request) {
    if (!isLocalOperatorCall(request) || !tokenAccepted(request.getHeader(TOKEN_HEADER))) {
      return ResponseEntity.notFound().build();
    }

    ReloadableSecrets.Result result = secrets.reload();

    Map<String, Object> body = new LinkedHashMap<>();
    body.put("status", result.status());
    body.put("applied", result.applied());
    if (result.detail() != null) body.put("detail", result.detail());
    body.put("properties", result.properties());
    body.put("graceSeconds", secrets.graceWindow().toSeconds());
    body.put("at", result.at().toString());

    // A rejected reload is a real failure an operator must see as one: the
    // service is still running, but on the previous secret, not the new one.
    return result.applied() ? ResponseEntity.ok(body) : ResponseEntity.unprocessableEntity().body(body);
  }

  /** True only for a request made directly to this service from this host. */
  static boolean isLocalOperatorCall(HttpServletRequest request) {
    if (!isLoopback(request.getRemoteAddr())) return false;
    for (String header : PROXY_HEADERS) {
      String value = request.getHeader(header);
      if (value != null && !value.isBlank()) return false;
    }
    return true;
  }

  private boolean tokenAccepted(String presented) {
    if (requiredToken.isEmpty()) return true;
    if (presented == null) return false;
    return MessageDigest.isEqual(
        requiredToken.getBytes(StandardCharsets.UTF_8), presented.getBytes(StandardCharsets.UTF_8));
  }

  static boolean isLoopback(String remoteAddress) {
    if (remoteAddress == null || remoteAddress.isBlank()) return false;
    try {
      return InetAddress.getByName(remoteAddress).isLoopbackAddress();
    } catch (UnknownHostException exception) {
      return false;
    }
  }
}
