package org.pario.npv.repo;

/*
 * Created by Temire - 04/07/2024 (23:21)
 */

import org.pario.npv.model.AdminUser;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface AdminUsers extends CrudRepository<AdminUser, Long> {
    boolean existsByEmailOrPhone(String email, String phone);
    // You can add custom query methods here if needed

    Optional<AdminUser> findByEmail(String email);

    Page<AdminUser> findAll(Pageable pageable);

    @Query("SELECT * FROM admin_users WHERE (:query IS NULL OR LOWER(first_name) LIKE :query ESCAPE '!' OR LOWER(last_name) LIKE :query ESCAPE '!' OR LOWER(email) LIKE :query ESCAPE '!') AND (:active IS NULL OR active = :active) AND (:choice IS NULL OR role = :choice) ORDER BY id DESC LIMIT :limit OFFSET :offset")
    java.util.List<AdminUser> search(@Param("query") String query, @Param("active") Boolean active,
            @Param("choice") String choice, @Param("limit") int limit, @Param("offset") long offset);

    @Query("SELECT COUNT(*) FROM admin_users WHERE (:query IS NULL OR LOWER(first_name) LIKE :query ESCAPE '!' OR LOWER(last_name) LIKE :query ESCAPE '!' OR LOWER(email) LIKE :query ESCAPE '!') AND (:active IS NULL OR active = :active) AND (:choice IS NULL OR role = :choice)")
    long countSearch(@Param("query") String query, @Param("active") Boolean active, @Param("choice") String choice);
}