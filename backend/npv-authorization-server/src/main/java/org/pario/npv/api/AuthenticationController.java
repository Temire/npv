package org.pario.npv.api;

import lombok.extern.slf4j.Slf4j;
import org.pario.npv.api.request.ManageUserRequest;
import org.pario.npv.api.responses.RegistrationResponse;
import org.pario.npv.model.User;
import org.pario.npv.dtos.LoginUserDto;
import org.pario.npv.dtos.RegisterUserDto;
import org.pario.npv.api.responses.LoginResponse;
import org.pario.npv.services.AuthenticationService;
import org.pario.npv.services.JwtService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequestMapping("/auth")
@RestController
public class AuthenticationController {
    private final JwtService jwtService;
    private final AuthenticationService authenticationService;

    public AuthenticationController(JwtService jwtService, AuthenticationService authenticationService) {
        this.jwtService = jwtService;
        this.authenticationService = authenticationService;
    }

    @PostMapping("/signup")
    public ResponseEntity<RegistrationResponse> register(@RequestBody RegisterUserDto registerUserDto) {
        User registeredUser = authenticationService.signup(registerUserDto);

        return ResponseEntity.ok(RegistrationResponse.builder()
                        .email(registeredUser.getEmail())
                        .fullName(registeredUser.getFullName())
                        .createdDate(registeredUser.getCreatedAt().toGMTString())
                        .role(registeredUser.getRole().getName().name())
                .build());
    }

    @PostMapping("/authenticate")
    public ResponseEntity<LoginResponse> authenticate(@RequestBody LoginUserDto loginUserDto) {
        User authenticatedUser = authenticationService.authenticate(loginUserDto);
        log.info("{}",authenticatedUser.getUsername());
        String jwtToken = jwtService.generateToken(authenticatedUser);
        LoginResponse loginResponse = new LoginResponse().setToken(jwtToken).setExpiresIn(jwtService.getExpirationTime());
        return ResponseEntity.ok(loginResponse);
    }

    @PostMapping("/update")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> update(@RequestBody RegisterUserDto registerUserDto, Authentication authentication) {
        if (authentication == null || !authentication.getName().equalsIgnoreCase(registerUserDto.getEmail())) {
            throw new AccessDeniedException("Users may only update their own account.");
        }
        authenticationService.update(registerUserDto);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/manage")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Void> manage(@RequestBody ManageUserRequest request) {
        authenticationService.manage(request);
        return ResponseEntity.ok().build();
    }
}