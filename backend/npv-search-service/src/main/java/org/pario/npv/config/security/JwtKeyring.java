package org.pario.npv.config.security;

import java.security.Key;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwsHeader;
import io.jsonwebtoken.SigningKeyResolver;
import io.jsonwebtoken.SigningKeyResolverAdapter;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

/**
 * The HMAC keys a platform JWT may be signed with, each under an id.
 *
 * <p><b>Why the JWT key cannot be rotated like the link-signing secret.</b>
 * Replacing a single shared key invalidates every token already in circulation,
 * which signs every user out. The reload grace window used for
 * {@code app.cdn.link-signing-secret} is the wrong tool here: a signed download
 * link lives 600 seconds, but an access token can be presented for renewal for
 * as long as its <em>session</em> lasts, and the verifier has no way to tell
 * which of two keys a given token was signed with - so it would have to try
 * both, and "try every key" is how a retired key stays live forever.
 *
 * <p><b>What versioning changes.</b> The signer names the key it used in the
 * token's own {@code kid} header. A verifier derives the expected signature with
 * <em>that</em> key, so a new key can be introduced for new tokens while tokens
 * already issued keep verifying under the old one, and a retired key stops being
 * accepted the moment it is removed from the keyring - deliberately, not after a
 * window nobody is tracking.
 *
 * <p><b>Reading a key id out of the token is safe here, and this is why.</b> The
 * {@code kid} header is attacker-controlled, so it is used only as a lookup into
 * this fixed, locally configured keyring. An id that is not in the keyring is
 * rejected; nothing is ever fetched from a URL named in the token, and no key
 * type other than HMAC is accepted. An attacker can therefore choose which of
 * our keys we check against, which gains them nothing, and cannot introduce one.
 *
 * <p><b>How it is configured, provider-neutrally.</b> Keys are ordinary Spring
 * properties, so any provider supplies them through the config-tree directory
 * (see infra/secrets/README.md) as one file per key:
 *
 * <pre>
 *   security.jwt.secret-keys.v1      &lt;- the key in use today
 *   security.jwt.secret-keys.v2      &lt;- added at the first rotation
 *   security.jwt.active-key-id = v2  &lt;- set on the signer last
 * </pre>
 *
 * <p><b>Nothing has to change to deploy this.</b> With no keyring configured the
 * existing single {@code security.jwt.secret-key} is used, filed under
 * {@code security.jwt.legacy-key-id} (default {@code v1}), which is also the
 * default active id. A token that carries no {@code kid} at all - every token
 * issued before this class existed - is verified with exactly that key, so no
 * session in flight is disturbed by deploying this.
 *
 * <p><b>The one rule an operator must not get wrong:</b> keep a retired key in
 * the keyring for at least as long as a session may still be renewed, not merely
 * as long as an access token lives. {@code SessionService} accepts an expired
 * access token on the renewal path - its signature is still checked - so
 * dropping the key that signed it ends that session early. Remove the old key
 * only after the longest possible session has elapsed.
 */
@Slf4j
@Setter
@Component
@ConfigurationProperties(prefix = "security.jwt")
public class JwtKeyring {

    /** The pre-versioning setting, still honoured, filed under {@link #legacyKeyId}. */
    private String secretKey = "";

    /** Key id to Base64-encoded key material. An explicit entry wins over {@link #secretKey}. */
    private Map<String, String> secretKeys = new LinkedHashMap<>();

    /** The id new tokens are signed with and stamped with. */
    private String activeKeyId = "";

    /** The id the single pre-versioning key, and any token with no {@code kid}, is filed under. */
    private String legacyKeyId = "v1";

    /** The id to sign new tokens with. */
    public String activeKeyId() {
        return activeKeyId == null || activeKeyId.isBlank() ? legacyKeyId() : activeKeyId.trim();
    }

    /** The id a token carrying no {@code kid} header is verified under. */
    public String legacyKeyId() {
        return legacyKeyId == null || legacyKeyId.isBlank() ? "v1" : legacyKeyId.trim();
    }

    /** The ids this deployment holds material for. Ids only; never values. */
    public Set<String> keyIds() {
        return keyring().keySet();
    }

    /**
     * The key for one id, or null when this deployment does not hold it.
     *
     * @param keyId the {@code kid} from a token; blank or null means a token
     *              issued before versioning, which is the legacy key
     */
    public Key keyFor(String keyId) {
        String id = keyId == null || keyId.isBlank() ? legacyKeyId() : keyId.trim();
        String material = keyring().get(id);
        if (material == null || material.isBlank()) {
            // Named, never valued. Either a token signed with a key this deployment
            // has dropped, or a forged kid. Both must fail, and do.
            log.warn("No JWT key is configured under id '{}'", id);
            return null;
        }
        try {
            return Keys.hmacShaKeyFor(Decoders.BASE64.decode(material));
        } catch (RuntimeException invalid) {
            // Undecodable or too short for HS256. Reported without the value, and
            // treated as absent so one bad key cannot stop the others verifying.
            log.error("JWT key '{}' is not usable HS256 material: {}", id, invalid.getMessage());
            return null;
        }
    }

    /** The key to sign with, never null. */
    public Key activeKey() {
        Key key = keyFor(activeKeyId());
        if (key == null) {
            throw new IllegalStateException(
                    "No JWT signing key is configured under the active id '" + activeKeyId() + "'");
        }
        return key;
    }

    /**
     * Resolves the verification key from the token's own {@code kid}. An unknown
     * id is refused in the same way a bad signature is: the parse fails, the
     * request is unauthenticated, and no other key is tried.
     */
    public SigningKeyResolver resolver() {
        return new SigningKeyResolverAdapter() {
            @Override
            public Key resolveSigningKey(JwsHeader header, Claims claims) {
                String keyId = header == null ? null : header.getKeyId();
                Key key = keyFor(keyId);
                if (key == null) {
                    throw new UnsupportedJwtException(
                            "Token names a JWT key id this service does not hold");
                }
                return key;
            }
        };
    }

    private Map<String, String> keyring() {
        Map<String, String> keyring = new LinkedHashMap<>();
        if (secretKey != null && !secretKey.isBlank()) {
            keyring.put(legacyKeyId(), secretKey);
        }
        // An explicit keyring entry overrides the legacy single key under the same
        // id, so a deployment can move from one to the other without a gap.
        secretKeys.forEach((id, material) -> {
            if (id != null && !id.isBlank() && material != null && !material.isBlank()) {
                keyring.put(id.trim(), material);
            }
        });
        return keyring;
    }
}
