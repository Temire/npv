package org.pario.npv.api.user;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.pario.npv.service.AccountSettingsService;
import org.pario.npv.service.AccountSettingsService.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;

@RestController
@RequestMapping("/api/v1/user")
@RequiredArgsConstructor
public class AccountSettingsApi {
    private final AccountSettingsService service;

    @GetMapping("/support/settings")
    public SupportSettings supportSettings() { return service.supportSettings(); }

    @PutMapping("/support/settings")
    public SupportSettings updateSupportSettings(@Valid @RequestBody SupportSettings settings) {
        return service.updateSupportSettings(settings);
    }

    @PostMapping("/support/messages")
    public ResponseEntity<Void> sendSupportMessage(Principal principal, @Valid @RequestBody SupportMessage message) {
        service.sendSupportMessage(principal.getName(), message);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/preferences")
    public Preferences preferences(Principal principal) { return service.preferences(principal.getName()); }

    @PutMapping("/preferences")
    public Preferences updatePreferences(Principal principal, @Valid @RequestBody Preferences preferences) {
        return service.updatePreferences(principal.getName(), preferences);
    }
}
