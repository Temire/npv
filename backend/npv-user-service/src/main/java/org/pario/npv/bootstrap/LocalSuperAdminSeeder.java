package org.pario.npv.bootstrap;

import org.pario.npv.model.AdminUser;
import org.pario.npv.model.enums.Role;
import org.pario.npv.repo.AdminUsers;
import org.springframework.context.annotation.Profile;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("local")
public class LocalSuperAdminSeeder implements CommandLineRunner {
    private final AdminUsers adminUsers;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public LocalSuperAdminSeeder(AdminUsers adminUsers) {
        this.adminUsers = adminUsers;
    }

    @Override
    public void run(String... args) {
        String email = "super.admin@email.com";
        if (adminUsers.findByEmail(email).isPresent()) {
            return;
        }

        adminUsers.save(AdminUser.builder()
                .firstName("Super")
                .lastName("Admin")
                .email(email)
                .password(passwordEncoder.encode("123456"))
                .role(Role.SUPER_ADMIN)
                .active(true)
                .build());
    }
}
