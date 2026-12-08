package org.pario.npv.service;

import lombok.RequiredArgsConstructor;
import org.pario.npv.api.user.PasswordApi.PasswordChange;
import org.pario.npv.client.auth.AccessClient;
import org.pario.npv.client.auth.request.AuthRequest;
import org.pario.npv.client.auth.request.PasswordUpdate;
import org.pario.npv.exception.UserNotFoundException;
import org.pario.npv.repo.Users;
import org.pario.npv.repo.AdminUsers;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PasswordService {
    private final Users users;
    private final AdminUsers admins;
    private final AccessClient access;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Transactional
    public void change(String email, boolean admin, PasswordChange request) {
        if (request.newPassword().equals(request.currentPassword()))
            throw new IllegalArgumentException("Choose a password different from your current password.");
        if (request.newPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("Password must not exceed 72 UTF-8 bytes.");
        var customer = admin ? null : users.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("Account not found"));
        var administrator = admin ? admins.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("Account not found")) : null;
        // Verify the current password with the authoritative authentication service.
        var auth = access.authenticate(AuthRequest.builder().email(email).password(request.currentPassword()).build());
        if (auth == null || auth.getToken() == null || auth.getToken().isBlank())
            throw new IllegalStateException("Password verification failed");
        access.updatePassword(new PasswordUpdate(email, request.newPassword()), "Bearer " + auth.getToken());
        var encoded = encoder.encode(request.newPassword());
        if (admin) admins.save(administrator.toBuilder().password(encoded).build());
        else users.save(customer.toBuilder().password(encoded).build());
    }
}
