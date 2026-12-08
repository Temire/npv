package org.pario.npv.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * One live passcode per recipient and purpose. Only the HMAC of the code is
 * stored, so the plain passcode exists solely in the delivered message.
 */
@Entity
@Table(name = "one_time_passcode",
        uniqueConstraints = @UniqueConstraint(name = "uk_otp_email_purpose", columnNames = {"email", "purpose"}))
@Getter
@Setter
public class OneTimePasscode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(nullable = false, length = 64)
    private String purpose;

    @Column(nullable = false, length = 128)
    private String codeHash;

    /**
     * The id of the pepper that produced {@link #codeHash}. Null means the row
     * was written before the pepper was versioned, which is read as the legacy
     * id - see OtpProperties. Recorded so the pepper can be replaced for new
     * passcodes without making the codes already emailed unverifiable.
     */
    @Column(name = "key_id", length = 64)
    private String keyId;

    @Column(nullable = false)
    private Instant sentAt;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private int attempts;

    @Column(nullable = false)
    private boolean consumed;

    @Version
    private Long version;
}
