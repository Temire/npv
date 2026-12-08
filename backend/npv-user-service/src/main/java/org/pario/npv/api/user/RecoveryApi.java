package org.pario.npv.api.user;
import lombok.RequiredArgsConstructor;
import org.pario.npv.client.auth.AccessClient;
import org.pario.npv.client.auth.RecoveryCalls;
import org.pario.npv.repo.Users;
import org.pario.npv.repo.AdminUsers;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import java.util.UUID;
@RestController @RequestMapping("/api/v1/user/recovery") @RequiredArgsConstructor
public class RecoveryApi {
 private final AccessClient access;
 private final Users users;
 private final AdminUsers admins;
 public record Request(String email) {}
 public record Challenge(UUID challengeId,int expiresIn,int resendAfter) {}
 public record Verify(UUID challengeId,String code) {}
 public record Proof(String resetToken) {}
 public record Reset(UUID challengeId,String resetToken,String newPassword) {}
 public record ResetResult(String email) {}
 @PostMapping("/request") public Challenge request(@RequestBody Request request) {return RecoveryCalls.call(()->access.requestRecovery(request));}
 @PostMapping("/verify") public Proof verify(@RequestBody Verify request) {return RecoveryCalls.call(()->access.verifyRecovery(request));}
 @PostMapping("/reset") @Transactional
 public ResponseEntity<Void> reset(@RequestBody Reset request) {
  // Identity comes only from successful proof verification upstream.
  var result=RecoveryCalls.call(()->access.resetPassword(request));
  if(result==null || result.email()==null || result.email().isBlank()) throw new IllegalStateException("Recovery did not return the verified account");
  var encoded=new BCryptPasswordEncoder().encode(request.newPassword());
  users.findByEmail(result.email()).ifPresent(user->users.save(user.toBuilder().password(encoded).build()));
  admins.findByEmail(result.email()).ifPresent(admin->admins.save(admin.toBuilder().password(encoded).build()));
  return ResponseEntity.noContent().build();
 }
}
