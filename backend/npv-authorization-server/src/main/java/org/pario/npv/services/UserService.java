package org.pario.npv.services;

import org.pario.npv.dtos.RegisterUserDto;
import org.pario.npv.model.Role;
import org.pario.npv.model.RoleEnum;
import org.pario.npv.model.User;
import org.pario.npv.repo.RoleRepository;
import org.pario.npv.repo.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<User> allUsers() {
        List<User> users = new ArrayList<>();

        userRepository.findAll().forEach(users::add);

        return users;
    }

    public User createAdministrator(RegisterUserDto input) {
        // Platform tokens know two administrator levels; every other staff role is ADMIN.
        RoleEnum level = "SUPER_ADMIN".equals(input.getRole()) ? RoleEnum.SUPER_ADMIN : RoleEnum.ADMIN;
        Optional<Role> optionalRole = roleRepository.findByName(level);

        if (optionalRole.isEmpty()) {
            throw new IllegalStateException("Role " + level + " is not seeded");
        }

        var user = new User()
                .setFullName(input.getFullName())
                .setEmail(input.getEmail())
                .setPassword(passwordEncoder.encode(input.getPassword()))
                .setRole(optionalRole.get());

        return userRepository.save(user);
    }

    public User updateUser(RegisterUserDto input) {
        Optional<User> optionalUser = userRepository.findByEmail(input.getEmail());

        if (optionalUser.isEmpty()) {
            return null;
        }
        var existingUser = optionalUser.get();
        String fullName = existingUser.getFullName();
        String email = existingUser.getEmail();
        String username = existingUser.getUsername();
        String password = existingUser.getPassword();
        if(StringUtils.hasText(input.getFullName())){
            fullName = input.getFullName();
        }
        if(StringUtils.hasText(input.getEmail())){
            email = input.getEmail();
            username = input.getEmail();
        }
        if(StringUtils.hasText(input.getPassword())){
            password = passwordEncoder.encode(input.getPassword());
        }

        var user = new User()
                .setFullName(fullName)
                .setEmail(email)
                .setPassword(password);

        return userRepository.save(user);
    }

}
