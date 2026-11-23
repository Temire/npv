package org.pario.npv.service;

/*
 * Created by Temire - 22/03/2024 (10:18)
 */

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.api.user.request.*;
import org.pario.npv.api.user.response.AuthUser;
import org.pario.npv.api.user.response.LoginResponse;
import org.pario.npv.api.user.response.RegistrationStepResponse;
import org.pario.npv.client.auth.AccessClient;
import org.pario.npv.client.auth.request.AuthRequest;
import org.pario.npv.client.auth.request.CreateUserRequest;
import org.pario.npv.client.auth.request.ManageRequest;
import org.pario.npv.client.auth.request.UpdateRequest;
import org.pario.npv.client.notification.NotificationClient;
import org.pario.npv.client.notification.request.EMail;
import org.pario.npv.client.notification.request.OTP;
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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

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
        var authUserResponse = accessClient.createUser(request);

        // Save the user to the database
        User savedUser = users.save(newUser);

        var response = RegistrationStepResponse.builder()
                .step(RegistrationStatus.STEP_1)
                .nextStep(RegistrationStatus.STEP_2)
                .userId(savedUser.getId())
                .email(authUserResponse.getEmail())
                .fullName(authUserResponse.getFullName())
                .createdDate(authUserResponse.getCreatedDate())
                .message("SUCCESSFUL")
                .role(authUserResponse.getRole()).build();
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
                .updatedDate(userUpdated.getModifiedDate().toString()).build());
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
                .updatedDate(userUpdated.getModifiedDate().toString()).build();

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
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new UserUnauthorizedException("Authentication is required");
        }
        boolean platformAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN")
                        || authority.getAuthority().equals("ROLE_SUPER_ADMIN"));
        if (!platformAdmin && !user.getEmail().equalsIgnoreCase(authentication.getName())) {
            throw new UserUnauthorizedException("User profile access is not permitted");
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
                        .build());

                LoginResponse loginResponse = LoginResponse.builder()
                        .user(AuthUser.of(user))
                        .jwt(AuthJwt.builder().
                                token(login.getToken()).
                                expiresIn(login.getExpiresIn())
                                .build())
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

    public ResponseEntity<AuthUser> manage(ManageUserRequest request) {
        var user = users.findById(request.getUserId())
                .orElseThrow(() -> new UserNotFoundException("User not found"));
        var manageUserRequest = ManageRequest.builder().email(user.getEmail()).activeStatus(request.isActiveStatus()).build();
        var updatedUser = user.toBuilder().active(request.isActiveStatus()).build();
        users.save(updatedUser);
        accessClient.manage(manageUserRequest);
        return ResponseEntity.ok(AuthUser.of(updatedUser));
    }

    public ResponseEntity<Page<User>> getAllUsers(int pageNumber, int pageSize) {
        var allUsers = users.findAll(PageRequest.of(pageNumber, pageSize));
        return ResponseEntity.ok(allUsers);
    }


    @Transactional
    public ResponseEntity<Void> changePassword(ChangePasswordRequest request) {
        var user = users.findByEmail(request.getEmail())
                .orElseThrow(() -> new UserNotFoundException("User not found"));
        var updateRequestBuilder = UpdateRequest.builder();
        var userBuilder = user.toBuilder();
        if (ChangeEvent.SEND_OTP.equals(request.getEvent())) {
            // SEND OTP
            var otp = OTP.builder().email(request.getEmail()).build();
            notificationClient.sendOTP(otp);
            try {
                var email = EMail.builder()
                        .toEmail(request.getEmail())
                        .subject(passwordResetSubject)
                        .message(passwordResetBody.formatted(otpPageLink))
                        .build();
                notificationClient.email(email);
            }catch(Exception ex){
                log.error("Exception {}", ex.getMessage(), ex);
            }
        }

        if (ChangeEvent.VERIFY_OTP.equals(request.getEvent())) {
            var otp = OTP.builder().otp(request.getOtp()).build();
            notificationClient.sendOTP(otp);
        }

        if (ChangeEvent.CHANGE_PASSWORD.equals(request.getEvent())) {
            if (request.getPassword() != null) {
                updateRequestBuilder.password(request.getPassword());
                userBuilder.password(passwordEncoder.encode(request.getPassword()));
            }
            var updatedUser = users.save(userBuilder.build());
            var updateRequest = updateRequestBuilder.build();
            accessClient.updateUser(updateRequest);

            try {
                var email = EMail.builder()
                        .toEmail(request.getEmail())
                        .subject(passwordChangeNotificationSubject)
                        .message(passwordChangeNotificationBody)
                        .build();
                notificationClient.email(email);
            }catch(Exception ex){
                log.error("Exception {}", ex.getMessage(), ex);
            }
        }
        return ResponseEntity.ok().build();
    }


    ///ADMIN USER FUNCTIONS
@Transactional
    public ResponseEntity<RegistrationStepResponse> addAdmin(BasicInfoRequest basicInfo) {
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
                .build();
        var authUserResponse = accessClient.createUser(request);

        // Save the user to the database
        AdminUser savedUser = adminUsers.save(newUser);

        var response = RegistrationStepResponse.builder()
                .step(RegistrationStatus.COMPLETED)
                .nextStep(RegistrationStatus.COMPLETED)
                .userId(savedUser.getId())
                .email(authUserResponse.getEmail())
                .fullName(authUserResponse.getFullName())
                .createdDate(authUserResponse.getCreatedDate())
                .message("SUCCESSFUL")
                .role(savedUser.getRole().name()).build();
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
                        .build());

                LoginResponse loginResponse = LoginResponse.builder()
                        .user(AuthUser.of(user))
                        .jwt(AuthJwt.builder().
                                token(login.getToken()).
                                expiresIn(login.getExpiresIn())
                                .build())
                        .build();
                return ResponseEntity.ok(loginResponse);
            } else throw new UserUnauthorizedException("Invalid credentials");
        } else throw new UserUnauthorizedException("Invalid credentials - [Role not permitted]");
    }

    public ResponseEntity<AuthUser> manageAdmin(ManageUserRequest request) {
        var user = adminUsers.findById(request.getUserId())
                .orElseThrow(() -> new UserNotFoundException("User not found"));
        var manageUserRequest = ManageRequest.builder().email(user.getEmail()).activeStatus(request.isActiveStatus()).build();
        var updatedUser = user.toBuilder().active(request.isActiveStatus()).build();
        adminUsers.save(updatedUser);
        accessClient.manage(manageUserRequest);
        return ResponseEntity.ok(AuthUser.of(updatedUser));
    }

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
        var allUsers = adminUsers.findAll(PageRequest.of(pageNumber, pageSize));
        return ResponseEntity.ok(allUsers);
    }
}
