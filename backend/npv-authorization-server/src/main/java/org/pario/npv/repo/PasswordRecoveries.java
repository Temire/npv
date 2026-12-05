package org.pario.npv.repo;
import jakarta.persistence.LockModeType;
import org.pario.npv.model.PasswordRecovery;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import java.util.Optional;
import java.util.UUID;
public interface PasswordRecoveries extends CrudRepository<PasswordRecovery,String> {
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select r from PasswordRecovery r where r.email = ?1")
 Optional<PasswordRecovery> lockByEmail(String email);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select r from PasswordRecovery r where r.challengeId = ?1")
 Optional<PasswordRecovery> lockByChallengeId(UUID challengeId);
}
