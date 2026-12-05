package org.pario.npv.services;

import lombok.extern.slf4j.Slf4j;
import org.pario.npv.api.request.ManageUserRequest;
import org.pario.npv.dtos.LoginUserDto;
import org.pario.npv.dtos.RegisterUserDto;
import org.pario.npv.model.Role;
import org.pario.npv.model.RoleEnum;
import org.pario.npv.model.User;
import org.pario.npv.repo.RoleRepository;
import org.pario.npv.repo.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class AuthenticationService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;

    public AuthenticationService(
        UserRepository userRepository,
        RoleRepository roleRepository,
        AuthenticationManager authenticationManager,
        PasswordEncoder passwordEncoder
    ) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User signup(RegisterUserDto input) {
        Optional<Role> optionalRole = roleRepository.findByName(RoleEnum.USER);

        if (optionalRole.isEmpty()) {
            return null;
        }

        var user = new User()
            .setFullName(input.getFullName())
            .setEmail(input.getEmail())
            .setPassword(passwordEncoder.encode(input.getPassword()))
            .setRole(optionalRole.get());

        return userRepository.save(user);
    }

    public User authenticate(LoginUserDto input) {
        log.info("Email:: {}", input.getEmail());
        Optional<User> optionalUser = userRepository.findByEmail(input.getEmail());
        if (optionalUser.isEmpty()) {
            return null;
        }

        var existingUser = optionalUser.get();
        if(existingUser.isDeleted()){
            throw new UsernameNotFoundException("User has ben deleted!");
        }

        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(
                input.getEmail(),
                input.getPassword()
            )
        );

        return userRepository.findByEmail(input.getEmail()).orElseThrow();
    }

    public List<User> allUsers() {
        List<User> users = new ArrayList<>();

        userRepository.findAll().forEach(users::add);

        return users;
    }

    public void update(RegisterUserDto input) {;
        Optional<User> optionalUser = userRepository.findByEmail(input.getEmail());
        if (optionalUser.isEmpty()) {
            throw new UsernameNotFoundException("User with email to found");
        }
        var existingUser = optionalUser.get();
        String password = existingUser.getPassword();
        String email = existingUser.getEmail();
        if(StringUtils.hasText(input.getPassword())){
            password = passwordEncoder.encode(input.getPassword());
        }
        if(StringUtils.hasText(input.getEmail())){
            email = input.getEmail();
        }
        var user = existingUser
                .setEmail(email)
                .setPassword(password);
        userRepository.save(user);
    }

    public void manage(ManageUserRequest input) {;
        Optional<User> optionalUser = userRepository.findByEmail(input.getEmail());
        if (optionalUser.isEmpty()) {
            throw new UsernameNotFoundException("User with email to found");
        }
        var existingUser = optionalUser.get();
        var user = existingUser
                .setDeleted(input.isActiveStatus());
        userRepository.save(user);
    }


}
