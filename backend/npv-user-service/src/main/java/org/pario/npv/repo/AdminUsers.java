package org.pario.npv.repo;

/*
 * Created by Temire - 04/07/2024 (23:21)
 */

import org.pario.npv.model.AdminUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface AdminUsers extends CrudRepository<AdminUser, Long> {
    boolean existsByEmailOrPhone(String email, String phone);
    // You can add custom query methods here if needed

    Optional<AdminUser> findByEmail(String email);

    Page<AdminUser> findAll(Pageable pageable);

}