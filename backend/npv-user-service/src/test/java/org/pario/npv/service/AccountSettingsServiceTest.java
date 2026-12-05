package org.pario.npv.service;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.pario.npv.client.notification.NotificationClient;
import org.pario.npv.client.notification.request.EMail;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class AccountSettingsServiceTest {
 @Test void supportUsesConfiguredDestinationAndIncludesReplyDetails() {
  JdbcTemplate jdbc=mock(JdbcTemplate.class); NotificationClient client=mock(NotificationClient.class);
  when(jdbc.queryForObject(anyString(), eq(String.class))).thenReturn("configured@example.com");
  new AccountSettingsService(jdbc,client).sendSupportMessage("account@example.com",
   new AccountSettingsService.SupportMessage("Name", "reply@example.com", "Help with property"));
  ArgumentCaptor<EMail> sent=ArgumentCaptor.forClass(EMail.class);verify(client).email(sent.capture());
  assertEquals("configured@example.com",sent.getValue().getToEmail());
  assertTrue(sent.getValue().getMessage().contains("account@example.com"));
  assertTrue(sent.getValue().getMessage().contains("reply@example.com"));
  assertTrue(sent.getValue().getMessage().contains("Help with property"));
 }
 @Test void deliveryFailureIsNotReportedAsSuccess() {
  JdbcTemplate jdbc=mock(JdbcTemplate.class); NotificationClient client=mock(NotificationClient.class);
  when(jdbc.queryForObject(anyString(), eq(String.class))).thenReturn("configured@example.com");
  when(client.email(any())).thenThrow(new IllegalStateException("Delivery unavailable"));
  assertThrows(IllegalStateException.class, () -> new AccountSettingsService(jdbc,client).sendSupportMessage("account@example.com",
   new AccountSettingsService.SupportMessage("Name", "reply@example.com", "Help")));
 }
}
