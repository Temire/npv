package org.pario.npv.service;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.pario.npv.api.user.request.BasicInfoRequest;
import org.pario.npv.client.auth.AccessClient;
import org.pario.npv.model.User;
import org.pario.npv.repo.AdminUsers;
import org.pario.npv.repo.Users;
import org.springframework.dao.DataIntegrityViolationException;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

/** PAR-1: a failed local insert must never leave an orphaned authorization-server login. */
class SignupOrderingTest {
 final Users users=mock(Users.class); final AdminUsers admins=mock(AdminUsers.class);
 final AccessClient access=mock(AccessClient.class);
 final UserService service=new UserService(users,admins,access,null);
 final BasicInfoRequest req=BasicInfoRequest.builder().firstName("Ada").lastName("Obi").gender("Female")
   .phone("2340000000000").email("ada@example.com").password("synthetic-password").build();

 @Test void localInsertFailureNeverCreatesRemoteLogin() {
  when(users.save(any())).thenThrow(new DataIntegrityViolationException("Data too long for column 'gender'"));
  assertThrows(DataIntegrityViolationException.class,()->service.registerStep1(req));
  verifyNoInteractions(access);
 }
 @Test void localRowIsWrittenBeforeRemoteLogin() {
  when(users.save(any())).thenAnswer(i->i.getArgument(0));
  when(access.createUser(any())).thenThrow(new IllegalStateException("auth unavailable"));
  assertThrows(IllegalStateException.class,()->service.registerStep1(req));
  InOrder order=inOrder(users,access);
  order.verify(users).save(argThat((User u)->"Female".equals(u.getGender())));
  order.verify(access).createUser(any());
 }
}
