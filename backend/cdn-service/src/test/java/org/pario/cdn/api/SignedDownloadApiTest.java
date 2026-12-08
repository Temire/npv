package org.pario.cdn.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.env.MockEnvironment;
import org.pario.cdn.services.FileStorageService;
import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import static org.junit.jupiter.api.Assertions.*;

class SignedDownloadApiTest {
  @TempDir Path temporary;
  private static final String KEY = "test-only-signing-key-at-least-32-characters";
  private String signature(String file, long expires) throws Exception {
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec(KEY.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
    return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal((file + "\n" + expires).getBytes(StandardCharsets.UTF_8)));
  }
  @Test void servesStoredBytesAndRejectsInvalidAccess() throws Exception {
    Path root = temporary.resolve("new nested/storage");
    new FileStorageService(new MockEnvironment().withProperty("app.cdn.dir", root.toString()));
    Files.writeString(root.resolve("42_photo.png"), "image bytes");
    var api = new SignedDownloadApi(root.toString(), KEY);
    long expires = System.currentTimeMillis()/1000 + 300;
    var response = api.download("42_photo.png", expires, signature("42_photo.png", expires));
    assertEquals(200, response.getStatusCode().value());
    assertEquals("image bytes", new String(response.getBody().getInputStream().readAllBytes()));
    assertEquals(404, api.download("42_photo.png", expires, "bad").getStatusCode().value());
    long expired = expires - 400;
    assertEquals(404, api.download("42_photo.png", expired, signature("42_photo.png", expired)).getStatusCode().value());
    assertEquals(404, api.download("42_missing.png", expires, signature("42_missing.png", expires)).getStatusCode().value());
    assertEquals(404, api.download("../outside", expires, signature("../outside", expires)).getStatusCode().value());
  }

  @Test void declaresPreviewableTypesInlineAndOtherTypesAsDownloads() throws Exception {
    Path root = temporary.resolve("preview-storage");
    new FileStorageService(new MockEnvironment().withProperty("app.cdn.dir", root.toString()));
    var api = new SignedDownloadApi(root.toString(), KEY);
    long expires = System.currentTimeMillis()/1000 + 300;

    for (String[] expected : new String[][] {
        {"7_photo.JPG", "image/jpeg"}, {"7_photo.png", "image/png"}, {"7_deed.pdf", "application/pdf"}}) {
      Files.writeString(root.resolve(expected[0]), "bytes");
      var response = api.download(expected[0], expires, signature(expected[0], expires));
      assertEquals(expected[1], response.getHeaders().getFirst("Content-Type"), expected[0]);
      assertTrue(response.getHeaders().getFirst("Content-Disposition").startsWith("inline"), expected[0]);
      assertEquals("nosniff", response.getHeaders().getFirst("X-Content-Type-Options"));
    }

    Files.writeString(root.resolve("7_archive.bin"), "bytes");
    var download = api.download("7_archive.bin", expires, signature("7_archive.bin", expires));
    assertEquals("application/octet-stream", download.getHeaders().getFirst("Content-Type"));
    assertTrue(download.getHeaders().getFirst("Content-Disposition").startsWith("attachment"));
  }
}
