package org.pario.npv.api.user;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.pario.npv.service.PasswordService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;

@RestController
@RequestMapping("/api/v1/user")
@RequiredArgsConstructor
public class PasswordApi {
    private final PasswordService service;
    public record PasswordChange(@NotBlank String currentPassword,
                                 @NotBlank @Size(min = 8, max = 72) String newPassword) {}
    @PutMapping("/password")
    public ResponseEntity<Void> customer(Principal principal, @Valid @RequestBody PasswordChange request) {
        service.change(principal.getName(), false, request);
        return ResponseEntity.noContent().build();
    }
    @PutMapping("/admin/password")
    public ResponseEntity<Void> admin(Principal principal, @Valid @RequestBody PasswordChange request) {
        service.change(principal.getName(), true, request);
        return ResponseEntity.noContent().build();
    }
}
