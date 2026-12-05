package org.pario.npv.model;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="password_recovery") @Getter @Setter
public class PasswordRecovery {
 @Id private String email;
 @Column(nullable=false) private UUID challengeId;
 @Column(nullable=false) private String codeHash;
 private String proofHash;
 @Column(nullable=false) private Instant expiresAt;
 @Column(nullable=false) private Instant sentAt;
 private int attempts;
 private boolean consumed;
}
