package org.pario.npv.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.pario.npv.model.PasswordRecovery;
import org.pario.npv.model.User;
import org.pario.npv.repo.PasswordRecoveries;
import org.pario.npv.repo.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PasswordRecoveryServiceTest {
 private final PasswordRecoveries recoveries=mock(PasswordRecoveries.class);
 private final UserRepository users=mock(UserRepository.class);
 private final PasswordEncoder encoder=mock(PasswordEncoder.class);
 private final RecoveryMailer mailer=mock(RecoveryMailer.class);
 private final PasswordRecoveryService service=new PasswordRecoveryService(recoveries,users,encoder,mailer);
 private PasswordRecovery recovery;
 @BeforeEach void setup() {
  recovery=new PasswordRecovery(); recovery.setEmail("owner@example.invalid");
  recovery.setChallengeId(UUID.randomUUID()); recovery.setExpiresAt(Instant.now().plusSeconds(600));
  recovery.setSentAt(Instant.now()); recovery.setCodeHash("hashed-code");
  when(recoveries.lockByChallengeId(recovery.getChallengeId())).thenReturn(Optional.of(recovery));
  when(encoder.matches("123456","hashed-code")).thenReturn(true);
 }
 @Test void missingProofNeverWritesPassword() {
  assertThrows(PasswordRecoveryService.InvalidRecovery.class,()->service.reset(recovery.getChallengeId(),null,"new-password"));
  verifyNoInteractions(users);
 }
 @Test void wrongAttemptsLockOutEvenCorrectCode() {
  for(int i=0;i<5;i++) assertThrows(PasswordRecoveryService.InvalidRecovery.class,()->service.verify(recovery.getChallengeId(),"000000"));
  assertEquals(5,recovery.getAttempts());
  assertThrows(PasswordRecoveryService.InvalidRecovery.class,()->service.verify(recovery.getChallengeId(),"123456"));
 }
 @Test void proofIsSingleUseAndAccountComesFromChallenge() {
  var proof=service.verify(recovery.getChallengeId(),"123456").resetToken();
  assertNotEquals(proof,recovery.getProofHash());
  var owner=new User();owner.setEmail(recovery.getEmail());
  when(users.findByEmail(recovery.getEmail())).thenReturn(Optional.of(owner));
  when(encoder.encode("new-password")).thenReturn("encoded-new-password");
  assertEquals(recovery.getEmail(),service.reset(recovery.getChallengeId(),proof,"new-password"));
  assertEquals("encoded-new-password",owner.getPassword());assertTrue(recovery.isConsumed());
  assertThrows(PasswordRecoveryService.InvalidRecovery.class,()->service.reset(recovery.getChallengeId(),proof,"new-password"));
  verify(users,times(1)).save(owner);
 }
 @Test void expiredChallengeCannotVerify() {
  recovery.setExpiresAt(Instant.now().minusSeconds(1));
  assertThrows(PasswordRecoveryService.InvalidRecovery.class,()->service.verify(recovery.getChallengeId(),"123456"));
 }
 @Test void unknownAddressDoesNotSendMail() {
  when(users.findByEmail("missing@example.invalid")).thenReturn(Optional.empty());
  assertNotNull(service.request("missing@example.invalid").challengeId());
  verifyNoInteractions(mailer,recoveries);
 }
 @Test void resendCooldownKeepsExistingChallenge() {
  when(users.findByEmail(recovery.getEmail())).thenReturn(Optional.of(new User()));
  when(recoveries.lockByEmail(recovery.getEmail())).thenReturn(Optional.of(recovery));
  assertEquals(recovery.getChallengeId(),service.request(recovery.getEmail()).challengeId());
  verifyNoInteractions(mailer);verify(recoveries,never()).save(any());
 }
}
