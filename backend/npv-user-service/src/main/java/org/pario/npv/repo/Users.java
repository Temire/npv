package org.pario.npv.repo;

/*
 * Created by Temire - 22/03/2024 (06:58)
 */

import org.pario.npv.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface Users extends CrudRepository<User, Long> {
    boolean existsByEmailOrPhone(String email, String phone);
    // You can add custom query methods here if needed

    Optional<User> findByEmail(String email);

    Page<User> findAll(Pageable pageable);

}

