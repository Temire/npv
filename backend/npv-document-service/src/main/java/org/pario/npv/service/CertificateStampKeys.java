package org.pario.npv.service;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

/**
 * The keys a certificate stamp code may be derived with, each under an id.
 *
 * <p><b>Why a certificate cannot be rotated like any other secret.</b> The stamp
 * code is an HMAC over the certificate's own identity, recomputed at verification
 * time rather than stored. With a single key, replacing that key silently
 * invalidates the stamp on every certificate ever issued - including the printed
 * and barcoded copies already in people's hands, which cannot be reissued
 * because nobody knows who holds them. A grace window does not help either: a
 * certificate of submission is a permanent document, so the window would have to
 * be forever.
 *
 * <p><b>What versioning changes.</b> Each certificate records the id of the key
 * that stamped it ({@code Certificate.stampKeyId}). Verification derives the code
 * with <em>that</em> key, not with whichever key is current. Rotation therefore
 * means <em>adding</em> a key and pointing new issuance at it; the old key stays
 * in the keyring so the certificates it stamped keep verifying, and no stamp ever
 * changes meaning.
 *
 * <p><b>How it is configured, provider-neutrally.</b> Keys are ordinary Spring
 * properties, so any provider can supply them through the config-tree directory
 * (see infra/secrets/README.md) as one file per key:
 *
 * <pre>
 *   certificate.signing-keys.v1      &lt;- the key that is in use today
 *   certificate.signing-keys.v2      &lt;- added at the first rotation
 *   certificate.active-signing-key-id = v2
 * </pre>
 *
 * <p><b>Nothing has to change to deploy this.</b> With no keyring configured, the
 * existing single {@code certificate.signing-key} is used under the id
 * {@code certificate.legacy-signing-key-id} (default {@code v1}), which is also
 * the default active id. Certificates issued before this class existed have no
 * recorded id and are verified with exactly that key, so every code already
 * printed still matches byte for byte.
 *
 * <p><b>One thing this deliberately does not do:</b> fall back to another key
 * when the recorded one is missing. A certificate whose key has been dropped from
 * the keyring fails to verify, loudly. Re-deriving it under the current key would
 * mean a certificate verifying against a stamp it was never issued with, which is
 * precisely the forgery the code exists to prevent. Keep retired keys; they are
 * verification material, not just secrets.
 */
@Slf4j
@Setter
@Component
@ConfigurationProperties(prefix = "certificate")
public class CertificateStampKeys {

    /**
     * The pre-versioning setting, still honoured. Treated as the key whose id is
     * {@link #legacySigningKeyId}.
     */
    private String signingKey = "";

    /** Id to key material. An explicit entry wins over {@link #signingKey}. */
    private Map<String, String> signingKeys = new LinkedHashMap<>();

    /** Id recorded on, and used to stamp, newly issued certificates. */
    private String activeSigningKeyId = "";

    /** Id under which the single pre-versioning key is filed. */
    private String legacySigningKeyId = "v1";

    /** The id to stamp new certificates with, and record on them. */
    public String activeKeyId() {
        return activeSigningKeyId == null || activeSigningKeyId.isBlank()
                ? legacyKeyId()
                : activeSigningKeyId.trim();
    }

    /** The id certificates stamped before versioning existed are verified under. */
    public String legacyKeyId() {
        return legacySigningKeyId == null || legacySigningKeyId.isBlank() ? "v1" : legacySigningKeyId.trim();
    }

    /**
     * The key material for one id, or null when this deployment does not hold it.
     *
     * @param keyId the id recorded on a certificate; blank or null means a
     *              certificate issued before versioning, which is the legacy key
     */
    public String keyFor(String keyId) {
        String id = keyId == null || keyId.isBlank() ? legacyKeyId() : keyId.trim();
        String key = keyring().get(id);
        if (key == null || key.isBlank()) {
            // Named, never valued. An operator seeing this has dropped a key that
            // certificates still reference, and must restore it from the provider.
            log.error("No certificate stamp key is configured under id '{}'; certificates stamped with it "
                    + "cannot be verified until that key is restored", id);
            return null;
        }
        return key;
    }

    /** True when this deployment can stamp a new certificate at all. */
    public boolean canStamp() {
        return keyFor(activeKeyId()) != null;
    }

    private Map<String, String> keyring() {
        Map<String, String> keyring = new LinkedHashMap<>();
        if (signingKey != null && !signingKey.isBlank()) {
            keyring.put(legacyKeyId(), signingKey);
        }
        // An explicit keyring entry overrides the legacy single key under the same
        // id, so a deployment can move from one to the other without a gap.
        signingKeys.forEach((id, key) -> {
            if (id != null && !id.isBlank() && key != null && !key.isBlank()) {
                keyring.put(id.trim(), key);
            }
        });
        return keyring;
    }
}
