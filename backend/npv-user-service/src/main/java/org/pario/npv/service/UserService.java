package org.pario.npv.service;

/*
 * Created by Temire - 22/03/2024 (10:18)
 */

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.api.user.RecoveryApi;
import org.pario.npv.api.user.request.*;
import org.pario.npv.api.user.response.AuthUser;
import org.pario.npv.api.user.response.ChangePasswordResponse;
import org.pario.npv.api.user.response.LoginResponse;
import org.pario.npv.api.user.response.RegistrationStepResponse;
import org.pario.npv.api.user.response.SessionResponse;
import org.pario.npv.client.auth.AccessClient;
import org.pario.npv.client.auth.request.AuthRequest;
import org.pario.npv.client.auth.request.CreateUserRequest;
import org.pario.npv.client.auth.RecoveryCalls;
import org.pario.npv.client.auth.request.ManageRequest;
import org.pario.npv.client.auth.request.SessionRefreshRequest;
import org.pario.npv.client.auth.request.UpdateRequest;
import org.pario.npv.client.notification.NotificationClient;
import org.pario.npv.client.notification.request.EMail;
import org.pario.npv.exception.ApplicationException;
import org.pario.npv.exception.UserAlreadyExistsException;
import org.pario.npv.exception.UserNotFoundException;
import org.pario.npv.exception.UserUnauthorizedException;
import org.pario.npv.model.AdminUser;
import org.pario.npv.model.AuthJwt;
import org.pario.npv.model.User;
import org.pario.npv.model.enums.ChangeEvent;
import org.pario.npv.model.enums.KycStatus;
import org.pario.npv.model.enums.RegistrationStatus;
import org.pario.npv.model.enums.Role;
import org.pario.npv.repo.AdminUsers;
import org.pario.npv.repo.Users;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientResponseException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    /**
     * One message for every reason a session cannot be renewed. The apps decide
     * what to tell the person from what they know locally — whether they went
     * idle or the session simply ran out — so this does not have to say.
     */
    private static final String SESSION_ENDED = "Your session has ended. Please sign in again.";

    private final Users users;
    private final AdminUsers adminUsers;
    private final AccessClient accessClient;
    private final NotificationClient notificationClient;
    BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    List<Role> admonRoles = new ArrayList<>(List.of(Role.ADMIN_USER_MGT, Role.ADMIN_PROPERTY_MGT, Role.ADMIN_SUBSCRIPTION_MGT, Role.SUPER_ADMIN));
    @Value("${email.templates.welcome.subject}")
    private String welcomeSubject;
    @Value("${email.templates.welcome.body}")
    private String welcomeBody;
    @Value("${email.templates.passwordReset.subject}")
    private String passwordResetSubject;
    @Value("${email.templates.passwordReset.body}")
    private String passwordResetBody;
    @Value("${email.templates.passwordChangeNotification.subject}")
    private String passwordChangeNotificationSubject;
    @Value("${email.templates.passwordChangeNotification.body}")
    private String passwordChangeNotificationBody;
    @Value("${email.templates.otp.otp-page-link}")
    private String otpPageLink;

    @Transactional
    public ResponseEntity<RegistrationStepResponse> registerStep1(BasicInfoRequest basicInfo) {
        // Check if a user with the provided email or phone already exists
        if (users.existsByEmailOrPhone(basicInfo.getEmail(), basicInfo.getPhone())) {
            throw new UserAlreadyExistsException("User with the provided email or phone already exists");
        }

        // Create a new User entity from the basic info
        User newUser = User.builder()
                .firstName(basicInfo.getFirstName())
                .middleName(basicInfo.getMiddleName())
                .lastName(basicInfo.getLastName())
                .gender(basicInfo.getGender())
                .phone(basicInfo.getPhone())
                .email(basicInfo.getEmail())
                .password(passwordEncoder.encode(basicInfo.getPassword()))
                .registrationStatus(RegistrationStatus.STEP_1) // Set registration status to STEP_1
                .role(Role.USER)
                .kycStatus(KycStatus.INCOMPLETE)
                .active(true)
                .build();

        String fullName = basicInfo.getFirstName() + " " + basicInfo.getLastName();

        CreateUserRequest request = CreateUserRequest.builder()
                .email(basicInfo.getEmail())
                .password(basicInfo.getPassword())
                .fullName(fullName)
                .build();
        // Save locally first: a constraint failure here then aborts before the
        // authorization server is called, and a failed remote call rolls this insert
        // back, so a failed sign-up never leaves an orphaned login behind.
        User savedUser = users.save(newUser);
        var authUserResponse = accessClient.createUser(request);

        var response = RegistrationStepResponse.builder()
                .step(RegistrationStatus.STEP_1)
                .nextStep(RegistrationStatus.STEP_2)
                .userId(savedUser.getId())
                .email(authUserResponse.getEmail())
                .message("SUCCESSFUL")
                .build();
        try {
//Send welcome email
            var email = EMail.builder()
                    .toEmail(request.getEmail())
                    .subject(welcomeSubject)
                    .message(welcomeBody.formatted(authUserResponse.getFullName()))
                    .build();
            notificationClient.email(email);
        }catch(Exception ex){
            log.error("Exception {}", ex.getMessage(), ex);
        }

        // Create and return the registration step response
        return ResponseEntity.status(201).body(response);
    }

    public ResponseEntity<RegistrationStepResponse> registerStep2(IdentificationInfoRequest identificationInfo) {
        // Fetch the user by ID from the database
        User user = users.findById(identificationInfo.getUserId())
                .orElseThrow(() -> new UserNotFoundException("User not found"));
        requireOwnerOrPlatformAdmin(user);

        if (RegistrationStatus.STEP_2.equals(user.getRegistrationStatus())) {
            return ResponseEntity.status(201).body(RegistrationStepResponse.builder()
                    .step(RegistrationStatus.STEP_2)
                    .nextStep(RegistrationStatus.LAST_STEP)
                    .userId(user.getId())
                    .message("ALREADY DONE PREVIOUSLY!").build());
        }

        // Update user with identification information
        User updatedUser = user.toBuilder()
                .idType(identificationInfo.getIdType())
                .idFile(identificationInfo.getFileUrl())
                .idNumber(identificationInfo.getIdNumber())
                .registrationStatus(RegistrationStatus.STEP_2)
                .kycStatus(KycStatus.ID_VERIFIED)
                .modifiedDate(new Date())// Set registration status to STEP_2
                .build();

        // Save the updated user to the database
        var userUpdated = users.save(updatedUser);
        // Create and return the registration step response
        return ResponseEntity.status(201).body(RegistrationStepResponse.builder()
                .step(RegistrationStatus.STEP_2)
                .userId(updatedUser.getId())
                .email(updatedUser.getEmail())
                .nextStep(RegistrationStatus.LAST_STEP)
                .message("SUCCESSFUL")
                .build());
    }

    public ResponseEntity<RegistrationStepResponse> registerComplete(AddressInfoRequest addressInfo) {
        // Fetch the user by ID from the database
        User user = users.findById(addressInfo.getUserId())
                .orElseThrow(() -> new UserNotFoundException("User not found"));
        requireOwnerOrPlatformAdmin(user);

        if (RegistrationStatus.COMPLETED.equals(user.getRegistrationStatus())) {
            return ResponseEntity.status(201).body(RegistrationStepResponse.builder()
                    .step(RegistrationStatus.COMPLETED)
                    .nextStep(null)
                    .userId(user.getId())
                    .message("REGISTRATION COMPLETED").build());
        }

        // Update user with address information
        User updatedUser = user.toBuilder()
                .addressLine1(addressInfo.getAddressLine1())
                .addressLine2(addressInfo.getAddressLine2())
                .city(addressInfo.getCity())
                .state(addressInfo.getState())
                .country(addressInfo.getCountry())
                .postalCode(addressInfo.getPostalCode())
                .registrationStatus(RegistrationStatus.COMPLETED) // Set registration status to STEP_3
                .kycStatus(KycStatus.COMPLETE)
                .build();

        var userUpdated = users.save(updatedUser);
        var response = RegistrationStepResponse.builder()
                .step(RegistrationStatus.COMPLETED)
                .userId(userUpdated.getId())
                .build();

        // Create and return the registration step response
        return ResponseEntity.status(201).body(response);
    }

    public ResponseEntity<User> getUser(String email) {
        var user = users.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User not found"));
        requireOwnerOrPlatformAdmin(user);
        return ResponseEntity.ok(user);
    }

    public ResponseEntity<User> getUser(long id) {
        var user = users.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found"));
        requireOwnerOrPlatformAdmin(user);
        return ResponseEntity.ok(user);
    }

    private void requireOwnerOrPlatformAdmin(User user) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof org.springframework.security.authentication.AnonymousAuthenticationToken) {
            throw new UserUnauthorizedException("Authentication is required");
        }
        boolean platformAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN")
                        || authority.getAuthority().equals("ROLE_SUPER_ADMIN"));
        if (!platformAdmin && !user.getEmail().equalsIgnoreCase(authentication.getName())) {
            // 403, not 401: the caller is signed in, just not allowed. A 401 here made the
            // web apps end a valid session.
            throw new org.springframework.security.access.AccessDeniedException("User profile access is not permitted");
        }
    }
    public ResponseEntity<LoginResponse> validateUser(LoginRequest request) {
        var user = users.findByEmail(request.getUsername())
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        if (!user.isActive()) {
            throw new UserUnauthorizedException("User is deactivated. Kindly contact the administrator!");
        }

        if (Arrays.stream(Role.values()).toList().contains(user.getRole())) {
            if (passwordEncoder.matches(request.getPassword(), user.getPassword())) {
                var login = accessClient.authenticate(AuthRequest.builder()
                        .password(request.getPassword())
                        .email(request.getUsername())
                        .rememberMe(request.isRememberMe())
                        .build());

                LoginResponse loginResponse = LoginResponse.builder()
                        .user(org.pario.npv.api.user.response.SessionUser.of(user))
                        .jwt(describe(login))
                        .build();
                return ResponseEntity.ok(loginResponse);
            } else throw new UserUnauthorizedException("Invalid credentials");
        } else throw new UserUnauthorizedException("Invalid credentials - [Role not defined]");
    }

    @Transactional
    public ResponseEntity<AuthUser> updateUser(long id, UpdateUserRequest request) {
        var user = users.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found"));
        requireOwnerOrPlatformAdmin(user);
        var updateRequestBuilder = UpdateRequest.builder();
        var userBuilder = user.toBuilder();
        if (request.getPhone() != null) {
            userBuilder.phone(request.getPhone());
        }
        if (request.getEmail() != null) {
            updateRequestBuilder.username(request.getEmail());
            userBuilder.email(request.getEmail());
        }
        if (request.getPassword() != null) {
            updateRequestBuilder.password(request.getPassword());
            userBuilder.password(passwordEncoder.encode(request.getPassword()));
        }
        if (request.getAddressLine1() != null) {
            userBuilder.addressLine1(request.getAddressLine1());
        }
        if (request.getAddressLine2() != null) {
            userBuilder.addressLine2(request.getAddressLine2());
        }
        if (request.getCity() != null) {
            userBuilder.city(request.getCity());
        }
        if (request.getState() != null) {
            userBuilder.state(request.getState());
        }
        if (request.getCountry() != null) {
            userBuilder.country(request.getCountry());
        }
        var updatedUser = users.save(userBuilder.build());
        var updateRequest = updateRequestBuilder.build();
        if (StringUtils.hasText(updateRequest.getPassword()) || StringUtils.hasText(updateRequest.getPassword())) {
            accessClient.updateUser(updateRequest);
        }
        return ResponseEntity.ok(AuthUser.of(updatedUser));
    }

    @Transactional
    public ResponseEntity<AuthUser> manage(ManageUserRequest request, String authorization) {
        var user = users.findById(request.getUserId())
                .orElseThrow(() -> new UserNotFoundException("User not found"));
        var manageUserRequest = ManageRequest.builder().email(user.getEmail()).activeStatus(request.isActiveStatus()).build();
        var updatedUser = user.toBuilder().active(request.isActiveStatus()).build();
        users.save(updatedUser);
        // Transactional: a refused remote call rolls the local flag back, so the two stores agree.
        accessClient.manage(manageUserRequest, authorization);
        return ResponseEntity.ok(AuthUser.of(updatedUser));
    }

    public ResponseEntity<Page<User>> getAllUsers(int pageNumber, int pageSize) {
        return getAllUsers(pageNumber, pageSize, null, null, null);
    }

    public ResponseEntity<Page<User>> getAllUsers(int pageNumber, int pageSize, String query, Boolean active, org.pario.npv.model.enums.KycStatus kycStatus) {
        var pageable = PageRequest.of(pageNumber, pageSize);
        String pattern = query == null || query.isBlank() ? null : "%" + query.trim().toLowerCase(java.util.Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String choice = kycStatus == null ? null : kycStatus.name();
        var allUsers = new org.springframework.data.domain.PageImpl<>(
                users.search(pattern, active, choice, pageSize, pageable.getOffset()), pageable,
                users.countSearch(pattern, active, choice));
        return ResponseEntity.ok(allUsers);
    }


    /**
     * Staged password reset for an account whose owner cannot sign in.
     * <p>
     * The emailed code and the proof it produces are owned by the authorization
     * server, because that proof is what unlocks the credential store. Each
     * step is therefore delegated rather than re-implemented here:
     * SEND_OTP issues the challenge, VERIFY_OTP exchanges the code for a
     * single-use reset token, and CHANGE_PASSWORD refuses to write a password
     * unless that token is presented. The account to update is taken from the
     * verified proof, never from the request body, so a caller cannot reset
     * somebody else's password by naming their address.
     * <p>
     * An authenticated holder of their current password should use
     * {@code PUT /api/v1/user/password} instead; this path exists for the
     * forgotten-password case.
     */
    @Transactional
    public ResponseEntity<ChangePasswordResponse> changePassword(ChangePasswordRequest request) {
        if (request.getEvent() == null) {
            throw new ApplicationException("Specify which change-password step to run", "400", 400);
        }

        if (ChangeEvent.SEND_OTP.equals(request.getEvent())) {
            // Deliberately does not reveal whether the address has an account:
            // the authorization server returns a challenge either way.
            var challenge = accessClient.requestRecovery(new RecoveryApi.Request(request.getEmail()));
            try {
                var email = EMail.builder()
                        .toEmail(request.getEmail())
                        .subject(passwordResetSubject)
                        .message(passwordResetBody.formatted(otpPageLink))
                        .build();
                notificationClient.email(email);
            } catch (Exception ex) {
                log.error("Exception {}", ex.getMessage(), ex);
            }
            return ResponseEntity.ok(ChangePasswordResponse.challenge(challenge));
        }

        if (ChangeEvent.VERIFY_OTP.equals(request.getEvent())) {
            // Verify, not re-send. Attempt limits and expiry live with the challenge.
            var proof = RecoveryCalls.call(() -> accessClient.verifyRecovery(
                    new RecoveryApi.Verify(request.getChallengeId(), request.getOtp())));
            return ResponseEntity.ok(ChangePasswordResponse.verified(proof.resetToken()));
        }

        if (ChangeEvent.CHANGE_PASSWORD.equals(request.getEvent())) {
            if (request.getChallengeId() == null || !StringUtils.hasText(request.getResetToken())) {
                throw new UserUnauthorizedException(
                        "Verify the code sent to your email before setting a new password");
            }
            var newPassword = StringUtils.hasText(request.getNewPassword())
                    ? request.getNewPassword() : request.getPassword();
            if (!StringUtils.hasText(newPassword)) {
                throw new ApplicationException("A new password is required", "400", 400);
            }
            var result = RecoveryCalls.call(() -> accessClient.resetPassword(new RecoveryApi.Reset(
                    request.getChallengeId(), request.getResetToken(), newPassword)));
            if (result == null || !StringUtils.hasText(result.email())) {
                throw new IllegalStateException("Recovery did not return the verified account");
            }
            // Identity comes from the verified proof, not from the submitted email.
            var verified = result.email();
            var encoded = passwordEncoder.encode(newPassword);
            users.findByEmail(verified).ifPresent(user -> users.save(user.toBuilder().password(encoded).build()));
            adminUsers.findByEmail(verified).ifPresent(admin -> adminUsers.save(admin.toBuilder().password(encoded).build()));

            try {
                var email = EMail.builder()
                        .toEmail(verified)
                        .subject(passwordChangeNotificationSubject)
                        .message(passwordChangeNotificationBody)
                        .build();
                notificationClient.email(email);
            } catch (Exception ex) {
                log.error("Exception {}", ex.getMessage(), ex);
            }
            return ResponseEntity.ok(ChangePasswordResponse.changed(verified));
        }
        throw new ApplicationException("Unsupported change-password step", "400", 400);
    }


    ///ADMIN USER FUNCTIONS
@Transactional
    public ResponseEntity<RegistrationStepResponse> addAdmin(BasicInfoRequest basicInfo, String authorization) {
        // Check if a user with the provided email or phone already exists
        if (users.existsByEmailOrPhone(basicInfo.getEmail(), basicInfo.getPhone())) {
            throw new UserAlreadyExistsException("User with the provided email or phone already exists");
        }

        Role role = basicInfo.getRole();

        if(Role.USER.equals(role)) {
            throw new ApplicationException("Invalid role for admin user", "409", 409);
        }

        // Create a new User entity from the basic info
        AdminUser newUser = AdminUser.builder()
                .firstName(basicInfo.getFirstName())
                .middleName(basicInfo.getMiddleName())
                .lastName(basicInfo.getLastName())
                .phone(basicInfo.getPhone())
                .email(basicInfo.getEmail())
                .password(passwordEncoder.encode(basicInfo.getPassword()))
                .role(role)
                .active(true)
                .build();

        String fullName = basicInfo.getFirstName() + " " + basicInfo.getLastName();

        CreateUserRequest request = CreateUserRequest.builder()
                .email(basicInfo.getEmail())
                .password(basicInfo.getPassword())
                .fullName(fullName)
                // The login token must carry an administrator role; /auth/signup would make
                // it a customer (ROLE_USER) and every admin screen would refuse it.
                .role(Role.SUPER_ADMIN.equals(role) ? "SUPER_ADMIN" : "ADMIN")
                .build();
        // Save locally first: a constraint failure here then aborts before the
        // authorization server is called, and a failed remote call rolls this insert
        // back, so a failed sign-up never leaves an orphaned login behind.
        AdminUser savedUser = adminUsers.save(newUser);
        // /admins requires SUPER_ADMIN: the caller's own token decides, not this service.
        accessClient.createAdministrator(request, authorization);

        var response = RegistrationStepResponse.builder()
                .step(RegistrationStatus.COMPLETED)
                .nextStep(RegistrationStatus.COMPLETED)
                .userId(savedUser.getId())
                .email(savedUser.getEmail())
                .message("SUCCESSFUL")
                .build();
        try {
            //Send welcome email
            var email = EMail.builder()
                    .toEmail(request.getEmail())
                    .subject(welcomeSubject)
                    .message(welcomeBody.formatted(fullName))
                    .build();
            notificationClient.email(email);
        }catch(Exception ex){
            log.error("Exception {}", ex.getMessage(), ex);
        }
        // Create and return the registration step response
        return ResponseEntity.status(201).body(response);
    }

    public ResponseEntity<LoginResponse> validateAdminUser(LoginRequest request) {
        var user = adminUsers.findByEmail(request.getUsername())
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        if (!user.isActive()) {
            throw new UserUnauthorizedException("User is deactivated. Kindly contact the administrator!");
        }

        if (admonRoles.contains(user.getRole())) {
            if (passwordEncoder.matches(request.getPassword(), user.getPassword())) {
                var login = accessClient.authenticate(AuthRequest.builder()
                        .password(request.getPassword())
                        .email(request.getUsername())
                        .rememberMe(request.isRememberMe())
                        .build());

                LoginResponse loginResponse = LoginResponse.builder()
                        .user(org.pario.npv.api.user.response.SessionUser.of(user))
                        .jwt(describe(login))
                        .build();
                return ResponseEntity.ok(loginResponse);
            } else throw new UserUnauthorizedException("Invalid credentials");
        } else throw new UserUnauthorizedException("Invalid credentials - [Role not permitted]");
    }

    /**
     * Issues the next access token of a session that has not timed out.
     * <p>
     * This only forwards: the authorization server owns the session's inactivity
     * and absolute limits and re-checks both, because a client that could decide
     * its own session was still alive would be no timeout at all. A refusal is
     * reported as 401 so the apps treat it the same as any other "sign in again".
     */
    public ResponseEntity<SessionResponse> refreshSession(RefreshSessionRequest request) {
        if (request == null || !StringUtils.hasText(request.getToken())) {
            throw new UserUnauthorizedException(SESSION_ENDED);
        }
        try {
            var refreshed = accessClient.refreshSession(
                    SessionRefreshRequest.builder().token(request.getToken()).build());
            return ResponseEntity.ok(SessionResponse.builder().jwt(describe(refreshed)).build());
        } catch (ApplicationException rejected) {
            if (rejected.getHttpStatus() >= 400 && rejected.getHttpStatus() < 500) {
                throw new UserUnauthorizedException(SESSION_ENDED);
            }
            return ResponseEntity.status(503).build();
        } catch (org.springframework.web.client.RestClientException rejected) {
            if (rejected instanceof RestClientResponseException response && response.getStatusCode().is4xxClientError()) {
                throw new UserUnauthorizedException(SESSION_ENDED);
            }
            return ResponseEntity.status(503).build();
        }
    }

    private AuthJwt describe(org.pario.npv.client.auth.response.AuthResponse session) {
        return AuthJwt.builder()
                .token(session.getToken())
                .expiresIn(session.getExpiresIn())
                .sessionExpiresAt(session.getSessionExpiresAt())
                .idleTimeoutMs(session.getIdleTimeoutMs())
                .rememberMe(session.isRememberMe())
                .build();
    }

    @Transactional
    public ResponseEntity<AuthUser> manageAdmin(ManageUserRequest request, String authorization) {
        var user = adminUsers.findById(request.getUserId())
                .orElseThrow(() -> new UserNotFoundException("User not found"));
        var manageUserRequest = ManageRequest.builder().email(user.getEmail()).activeStatus(request.isActiveStatus()).build();
        var updatedUser = user.toBuilder().active(request.isActiveStatus()).build();
        adminUsers.save(updatedUser);
        accessClient.manage(manageUserRequest, authorization);
        return ResponseEntity.ok(AuthUser.of(updatedUser));
    }

    // Transactional so a refused remote update (the authorization server only lets an
    // account change its own password) cannot leave the two password stores out of step.
    @Transactional
    public ResponseEntity<AuthUser> updateAdminUser(long id, UpdateAdminUser request) {
        var user = adminUsers.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        var userBuilder = user.toBuilder().password(passwordEncoder.encode(request.getPassword()));
        var updatedUser = adminUsers.save(userBuilder.build());

        var updateRequest = UpdateRequest.builder().password(request.getPassword()).build();
        accessClient.updateUser(updateRequest);

        return ResponseEntity.ok(AuthUser.of(updatedUser));
    }

    public ResponseEntity<AdminUser> getAdminUser(String email) {
        var user = adminUsers.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User not found"));
        return ResponseEntity.ok(user);
    }

    public ResponseEntity<AdminUser> getAdminUser(long id) {
        var user = adminUsers.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found"));
        return ResponseEntity.ok(user);
    }

    public ResponseEntity<Page<AdminUser>> getAllAdminUsers(int pageNumber, int pageSize) {
        return getAllAdminUsers(pageNumber, pageSize, null, null, null);
    }

    public ResponseEntity<Page<AdminUser>> getAllAdminUsers(int pageNumber, int pageSize, String query, Boolean active, org.pario.npv.model.enums.Role role) {
        var pageable = PageRequest.of(pageNumber, pageSize);
        String pattern = query == null || query.isBlank() ? null : "%" + query.trim().toLowerCase(java.util.Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String choice = role == null ? null : role.name();
        var allUsers = new org.springframework.data.domain.PageImpl<>(
                adminUsers.search(pattern, active, choice, pageSize, pageable.getOffset()), pageable,
                adminUsers.countSearch(pattern, active, choice));
        return ResponseEntity.ok(allUsers);
    }
}
