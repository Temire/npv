package org.pario.npv.repo;

import jakarta.persistence.LockModeType;
import org.pario.npv.model.OneTimePasscode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface OneTimePasscodes extends JpaRepository<OneTimePasscode, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from OneTimePasscode o where o.email = :email and o.purpose = :purpose")
    Optional<OneTimePasscode> lockByEmailAndPurpose(@Param("email") String email, @Param("purpose") String purpose);

    @Query("delete from OneTimePasscode o where o.expiresAt < :cutoff")
    @org.springframework.data.jpa.repository.Modifying
    int deleteExpiredBefore(@Param("cutoff") Instant cutoff);
}
