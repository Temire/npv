package org.pario.npv.services;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockMultipartFile;
import java.nio.file.Path;
import java.nio.file.Files;
import static org.junit.jupiter.api.Assertions.*;

class FileStorageServiceTest {
  @TempDir Path temporary;
  @Test void createsNestedDirectoryAndStoresBytesWithSignedLink() throws Exception {
    Path root = temporary.resolve("new nested/storage");
    var service = new FileStorageService(new MockEnvironment().withProperty("app.cdn.dir", root.toString()));
    service.fileFolderBaseUrl = "https://cdn.example.test/cdn/";
    service.linkSigningSecret = "test-only-signing-key-at-least-32-characters";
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
    assertThrows(RuntimeException.class, () -> new FileStorageService(new MockEnvironment().withProperty("app.cdn.dir", file.toString())));
  }
}
