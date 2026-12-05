package org.pario.npv.api;
import lombok.RequiredArgsConstructor;
import org.pario.npv.services.PasswordRecoveryService;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import java.util.UUID;
@RestController @RequestMapping("/auth/recovery") @RequiredArgsConstructor
public class PasswordRecoveryApi {
 private final PasswordRecoveryService service;
 public record Request(String email) {}
 public record ResetResult(String email) {}
 public record Verify(UUID challengeId,String code) {}
 public record Reset(UUID challengeId,String resetToken,String newPassword) {}
 @PostMapping("/request") public PasswordRecoveryService.Challenge request(@RequestBody Request request) {return service.request(request.email());}
 @PostMapping("/verify") public PasswordRecoveryService.Proof verify(@RequestBody Verify request) {return service.verify(request.challengeId(),request.code());}
 @PostMapping("/reset") public ResetResult reset(@RequestBody Reset request) {return new ResetResult(service.reset(request.challengeId(),request.resetToken(),request.newPassword()));}
}
