package org.pario.npv.services;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
/** Uses the existing NPV notification service and company SMTP delivery. */
@Service
public class RecoveryMailer {
 private final RestClient client;
 public RecoveryMailer(@Value("${recovery.notification-url:http://localhost:8596/api/v1/notifications}") String url) {
  var factory=new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build());
  factory.setReadTimeout(Duration.ofSeconds(15));
  client=RestClient.builder().baseUrl(url).requestFactory(factory).build();
 }
 public void send(String email,String code) {
  client.post().uri("/send").body(Map.of("recipientEmail",email,"emailSubject","Reset your NPV password",
   "emailMessage","Your password reset code is " + code + ". It expires in 10 minutes. If you did not request it, ignore this email."))
   .retrieve().toBodilessEntity();
 }
}
