package org.pario.npv.services;
import lombok.RequiredArgsConstructor;
import org.pario.npv.model.PasswordRecovery;
import org.pario.npv.repo.PasswordRecoveries;
import org.pario.npv.repo.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Service @RequiredArgsConstructor
public class PasswordRecoveryService {
 private final PasswordRecoveries recoveries;
 private final UserRepository users;
 private final PasswordEncoder encoder;
 private final RecoveryMailer mailer;
 private final SecureRandom random=new SecureRandom();
 public record Challenge(UUID challengeId, int expiresIn, int resendAfter) {}
 public record Proof(String resetToken) {}
 public static class InvalidRecovery extends ResponseStatusException {
  public InvalidRecovery() { super(HttpStatus.BAD_REQUEST,"The recovery code or session is invalid or expired. Request a new code."); }
 }
 @Transactional
 public Challenge request(String email) {
  email=normalize(email);
  var user=users.findByEmail(email);
  if(user.isEmpty() || user.get().isDeleted()) return new Challenge(UUID.randomUUID(),600,60);
  var now=Instant.now();
  var existing=recoveries.lockByEmail(email);
  if(existing.isPresent() && existing.get().getSentAt().plusSeconds(60).isAfter(now))
   return new Challenge(existing.get().getChallengeId(),Math.max(0,(int)java.time.Duration.between(now,existing.get().getExpiresAt()).getSeconds()),60);
  var recovery=existing.orElseGet(PasswordRecovery::new);
  var code=String.format("%06d",random.nextInt(1000000));
  recovery.setEmail(email); recovery.setChallengeId(UUID.randomUUID());
  recovery.setCodeHash(encoder.encode(code)); recovery.setProofHash(null);
  recovery.setSentAt(now); recovery.setExpiresAt(now.plusSeconds(600));
  recovery.setAttempts(0); recovery.setConsumed(false);
  recoveries.save(recovery); mailer.send(email,code);
  return new Challenge(recovery.getChallengeId(),600,60);
 }
 @Transactional(noRollbackFor=InvalidRecovery.class)
 public Proof verify(UUID challengeId,String code) {
  var recovery=recoveries.lockByChallengeId(challengeId).orElseThrow(InvalidRecovery::new);
  check(recovery);
  if(recovery.getProofHash()!=null || recovery.getAttempts()>=5) throw new InvalidRecovery();
  recovery.setAttempts(recovery.getAttempts()+1); recoveries.save(recovery);
  if(code==null || !code.matches("[0-9]{6}") || !encoder.matches(code,recovery.getCodeHash())) throw new InvalidRecovery();
  byte[] bytes=new byte[32];random.nextBytes(bytes);
  var proof=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  recovery.setProofHash(hash(proof)); recoveries.save(recovery);
  return new Proof(proof);
 }
 @Transactional
 public String reset(UUID challengeId,String proof,String password) {
  if(password==null || password.isBlank() || password.length()<8 || password.getBytes(StandardCharsets.UTF_8).length>72)
   throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Use at least 8 characters and at most 72 UTF-8 bytes.");
  var recovery=recoveries.lockByChallengeId(challengeId).orElseThrow(InvalidRecovery::new);
  check(recovery);
  if(proof==null || proof.length()>128 || recovery.getProofHash()==null || !MessageDigest.isEqual(hash(proof).getBytes(StandardCharsets.UTF_8),recovery.getProofHash().getBytes(StandardCharsets.UTF_8)))
   throw new InvalidRecovery();
  var user=users.findByEmail(recovery.getEmail()).orElseThrow(InvalidRecovery::new);
  if(user.isDeleted()) throw new InvalidRecovery();
  user.setPassword(encoder.encode(password)); users.save(user);
  recovery.setConsumed(true); recovery.setProofHash(null); recoveries.save(recovery);
  return recovery.getEmail();
 }
 private void check(PasswordRecovery r) {
  if(r.isConsumed() || !r.getExpiresAt().isAfter(Instant.now())) throw new InvalidRecovery();
 }
 private String normalize(String email) {
  if(email==null || email.length()>100 || !email.trim().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
   throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Enter a valid email address.");
  return email.trim().toLowerCase(java.util.Locale.ROOT);
 }
 private String hash(String proof) {
  try { return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(proof.getBytes(StandardCharsets.UTF_8))); }
  catch(java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
 }
}
