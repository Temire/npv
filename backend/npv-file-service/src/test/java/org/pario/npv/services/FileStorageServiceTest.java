package org.pario.npv.services;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.pario.npv.config.ReloadableSecrets;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockMultipartFile;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class FileStorageServiceTest {
  @TempDir Path temporary;
  private static final String KEY = "test-only-signing-key-at-least-32-characters";

  private static ReloadableSecrets signingWith(String secret) {
    return ReloadableSecrets.fixed(Map.of(FileStorageService.SIGNING_SECRET, secret));
  }

  @Test void createsNestedDirectoryAndStoresBytesWithSignedLink() throws Exception {
    Path root = temporary.resolve("new nested/storage");
    var service = new FileStorageService(
        new MockEnvironment().withProperty("app.cdn.dir", root.toString()), signingWith(KEY));
    service.fileFolderBaseUrl = "https://cdn.example.test/cdn/";
    service.linkTtlSeconds = 300;
    byte[] bytes = "test PDF bytes".getBytes();
    var result = service.storeFile(new MockMultipartFile("file", "test.pdf", "application/pdf", bytes), "42");
    assertArrayEquals(bytes, Files.readAllBytes(root.resolve(result.getFileName())));
    assertTrue(result.getFileUrl().startsWith("https://cdn.example.test/cdn/42_"));
    assertTrue(result.getFileUrl().contains("&signature="));
    assertFalse(result.getFileUrl().contains("cdn//"));
    assertThrows(IllegalArgumentException.class, () -> service.createDownloadUrl("../outside.pdf"));
    assertThrows(IllegalArgumentException.class, () -> service.createDownloadUrl("42_missing.pdf"));
  }

  @Test void refusesAFileAsStorageDirectory() throws Exception {
    Path file = Files.writeString(temporary.resolve("file"), "occupied");
    assertThrows(RuntimeException.class, () -> new FileStorageService(
        new MockEnvironment().withProperty("app.cdn.dir", file.toString()), signingWith(KEY)));
  }

  @Test void signsWithTheRotatedSecretWithoutBeingRestarted() throws Exception {
    // The provider's materializer rewrites the config-tree directory of a
    // running service; a reload must change what new links are signed with, or
    // the old secret could never actually be retired.
    Path root = temporary.resolve("rotating/storage");
    Path secretsDir = Files.createDirectories(temporary.resolve("secrets"));
    Files.writeString(secretsDir.resolve(FileStorageService.SIGNING_SECRET), KEY);

    var secrets = new ReloadableSecrets(
        new MockEnvironment().withProperty(FileStorageService.SIGNING_SECRET, KEY),
        secretsDir.toString(), 600);
    var service = new FileStorageService(
        new MockEnvironment().withProperty("app.cdn.dir", root.toString()), secrets);
    service.fileFolderBaseUrl = "https://cdn.example.test/cdn/";
    service.linkTtlSeconds = 300;

    var stored = service.storeFile(
        new MockMultipartFile("file", "deed.pdf", "application/pdf", "bytes".getBytes()), "42");
    String before = signatureOf(service.createDownloadUrl(stored.getFileName()));

    String rotated = "rotated-signing-key-at-least-32-characters";
    Files.writeString(secretsDir.resolve(FileStorageService.SIGNING_SECRET), rotated);
    assertTrue(secrets.reload().applied());

    String after = signatureOf(service.createDownloadUrl(stored.getFileName()));
    assertNotEquals(before, after, "a link minted after the rotation must use the new secret");

    // And the signing side never signs with the retired secret, even though
    // cdn-service still accepts it for the grace window.
    assertEquals(rotated, secrets.current(FileStorageService.SIGNING_SECRET));
  }

  @Test void refusesToSignWithAnUnusablyShortSecret() throws Exception {
    Path root = temporary.resolve("short-key/storage");
    var service = new FileStorageService(
        new MockEnvironment().withProperty("app.cdn.dir", root.toString()), signingWith("too-short"));
    service.fileFolderBaseUrl = "https://cdn.example.test/cdn/";
    service.linkTtlSeconds = 300;
    Files.createDirectories(root);
    Files.writeString(root.resolve("42_deed.pdf"), "bytes");

    assertThrows(IllegalStateException.class, () -> service.createDownloadUrl("42_deed.pdf"));
  }

  private static String signatureOf(String url) {
    return url.substring(url.indexOf("&signature=") + "&signature=".length());
  }
}
