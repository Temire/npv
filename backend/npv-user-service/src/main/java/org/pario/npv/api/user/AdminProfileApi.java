package org.pario.npv.api.user;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.pario.npv.model.AdminUser;
import org.pario.npv.repo.AdminUsers;
import org.pario.npv.exception.UserNotFoundException;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;

@RestController
@RequestMapping("/api/v1/user/admin/profile")
@RequiredArgsConstructor
public class AdminProfileApi {
    private final AdminUsers admins;
    public record ProfileUpdate(@NotBlank @Size(max = 100) String firstName,
                                @NotBlank @Size(max = 100) String lastName,
                                @NotBlank @Size(max = 30) String phone) {}
    @PutMapping
    public AdminUser update(Principal principal, @Valid @RequestBody ProfileUpdate request) {
        var admin = admins.findByEmail(principal.getName())
                .orElseThrow(() -> new UserNotFoundException("Admin profile not found"));
        return admins.save(admin.toBuilder().firstName(request.firstName().trim())
                .lastName(request.lastName().trim()).phone(request.phone().trim()).build());
    }
}
