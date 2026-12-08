package org.pario.npv.repo;

/*
 * Created by Temire - 22/03/2024 (06:58)
 */

import org.pario.npv.model.User;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface Users extends CrudRepository<User, Long> {
    boolean existsByEmailOrPhone(String email, String phone);
    // You can add custom query methods here if needed

    Optional<User> findByEmail(String email);

    Page<User> findAll(Pageable pageable);

    @Query("SELECT * FROM users WHERE (:query IS NULL OR LOWER(first_name) LIKE :query ESCAPE '!' OR LOWER(last_name) LIKE :query ESCAPE '!' OR LOWER(email) LIKE :query ESCAPE '!') AND (:active IS NULL OR active = :active) AND (:choice IS NULL OR kyc_status = :choice) ORDER BY id DESC LIMIT :limit OFFSET :offset")
    java.util.List<User> search(@Param("query") String query, @Param("active") Boolean active,
            @Param("choice") String choice, @Param("limit") int limit, @Param("offset") long offset);

    @Query("SELECT COUNT(*) FROM users WHERE (:query IS NULL OR LOWER(first_name) LIKE :query ESCAPE '!' OR LOWER(last_name) LIKE :query ESCAPE '!' OR LOWER(email) LIKE :query ESCAPE '!') AND (:active IS NULL OR active = :active) AND (:choice IS NULL OR kyc_status = :choice)")
    long countSearch(@Param("query") String query, @Param("active") Boolean active, @Param("choice") String choice);
}

