package org.pario.npv.api.user;

/*
 * Created by Temire - 22/03/2024 (10:13)
 */

import jakarta.validation.Valid;
import org.pario.npv.api.user.request.*;
import org.pario.npv.api.user.response.AuthUser;
import org.pario.npv.api.user.response.ChangePasswordResponse;
import org.pario.npv.api.user.response.LoginResponse;
import org.pario.npv.api.user.response.RegistrationStepResponse;
import org.pario.npv.model.AdminUser;
import org.pario.npv.model.User;
import org.pario.npv.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/user")
public class UserApi {

    @Autowired
    private UserService userService;


    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return userService.validateUser(request);
    }

    @PostMapping("/session/refresh")
    public ResponseEntity<org.pario.npv.api.user.response.SessionResponse> refreshSession(
            @RequestBody RefreshSessionRequest request) {
        return userService.refreshSession(request);
    }

    @PostMapping("/admin/login")
    public ResponseEntity<LoginResponse> adminLogin(@Valid @RequestBody LoginRequest request) {
        return userService.validateAdminUser(request);
    }

    @PostMapping("/admin/create")
    public ResponseEntity<RegistrationStepResponse> addAdmin(@Valid @RequestBody BasicInfoRequest basicInfo,
            @RequestHeader("Authorization") String authorization) {
        return userService.addAdmin(basicInfo, authorization);
    }

    @PutMapping("/manage-admin")
    public ResponseEntity<AuthUser> manageAdmin(@RequestBody ManageUserRequest request,
            @RequestHeader("Authorization") String authorization) {
        return userService.manageAdmin(request, authorization);
    }

    @PutMapping("/update-admin-password/{id}")
    public ResponseEntity<AuthUser> updateAdmin(@PathVariable(name = "id") long id, @RequestBody UpdateAdminUser request) {
        return userService.updateAdminUser(id, request);
    }

    @GetMapping("/admin/email/{email}")
    public ResponseEntity<AdminUser> getAdminUserByEmail(@PathVariable(name = "email") String email) {
        return userService.getAdminUser(email);
    }

    @GetMapping("/admin/id/{id}")
    public ResponseEntity<AdminUser> getAdminUserById(@PathVariable(name = "id") long id) {
        return userService.getAdminUser(id);
    }

    @GetMapping("/admin/all")
    public ResponseEntity<Page<AdminUser>> getAllAdminUsers(@RequestParam(defaultValue = "0") int pageNumber, @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String query, @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) org.pario.npv.model.enums.Role role) {
        return userService.getAllAdminUsers(pageNumber, pageSize, query, active, role);
    }

    @PostMapping("/registration/step1")
    public ResponseEntity<RegistrationStepResponse> registerStep1(@Valid @RequestBody BasicInfoRequest basicInfo) {
        return userService.registerStep1(basicInfo);
    }

    @PostMapping(value = "/registration/step2")
    public ResponseEntity<RegistrationStepResponse> registerStep2(@Valid @RequestBody IdentificationInfoRequest identificationInfo){
         return userService.registerStep2(identificationInfo);
    }

    @PostMapping("/registration/complete")
    public ResponseEntity<RegistrationStepResponse> registerComplete(@Valid @RequestBody AddressInfoRequest addressInfo) {
        return userService.registerComplete(addressInfo);
    }

    @GetMapping("/email/{email}")
    public ResponseEntity<User> getUserByEmail(@PathVariable(name = "email") String email) {
        return userService.getUser(email);
    }

    @GetMapping("/id/{id}")
    public ResponseEntity<User> getUserById(@PathVariable(name = "id") long id) {
        return userService.getUser(id);
    }

    @PutMapping("/{id}")
    public ResponseEntity<AuthUser> updateUser(@PathVariable(name = "id") long id, @RequestBody UpdateUserRequest request) {
        return userService.updateUser(id, request);
    }

    @GetMapping("/all")
    public ResponseEntity<Page<User>> getAllUsers(@RequestParam(defaultValue = "0") int pageNumber, @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String query, @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) org.pario.npv.model.enums.KycStatus kycStatus) {
        return userService.getAllUsers(pageNumber, pageSize, query, active, kycStatus);
    }

    @PutMapping("/manage")
    public ResponseEntity<AuthUser> manage(@RequestBody ManageUserRequest request,
            @RequestHeader("Authorization") String authorization) {
        return userService.manage(request, authorization);
    }

    /**
     * Staged forgotten-password reset. CHANGE_PASSWORD only succeeds when it
     * carries the single-use proof returned by a successful VERIFY_OTP.
     */
    @PostMapping("/change-password")
    public ResponseEntity<ChangePasswordResponse> forgotPassword(@RequestBody ChangePasswordRequest request) {
        return userService.changePassword(request);
    }
}

