package org.pario.cdn.api;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/cdn")
public class SignedDownloadApi {
  private final Path storageRoot;
  private final byte[] signingSecret;

  public SignedDownloadApi(@Value("${app.cdn.dir}") String storageDirectory,
      @Value("${app.cdn.link-signing-secret:}") String signingSecret) {
    this.storageRoot = Paths.get(storageDirectory).toAbsolutePath().normalize();
    this.signingSecret = signingSecret.getBytes(StandardCharsets.UTF_8);
  }

  @GetMapping("/{fileName:.+}")
  public ResponseEntity<Resource> download(@PathVariable String fileName,
      @RequestParam long expires, @RequestParam String signature) throws Exception {
    long now = System.currentTimeMillis() / 1000;
    if (signingSecret.length < 32 || !fileName.matches("[A-Za-z0-9._-]+")
        || fileName.equals(".") || fileName.equals("..") || expires < now || expires > now + 600
        || !MessageDigest.isEqual(sign(fileName, expires), decode(signature))) {
      return ResponseEntity.notFound().build();
    }
    Path file = storageRoot.resolve(fileName).normalize();
    if (!file.startsWith(storageRoot) || !Files.isRegularFile(file)) return ResponseEntity.notFound().build();
    String contentType = contentTypeOf(fileName);
    // A browser only renders an image or a document in place when the declared type is the real
    // one. Files.probeContentType depends on host mime mappings, which a slim container image
    // does not carry, so it answered octet-stream there and every preview downloaded instead.
    return ResponseEntity.ok().cacheControl(CacheControl.noStore())
        .header(HttpHeaders.CONTENT_TYPE, contentType)
        .header(HttpHeaders.CONTENT_DISPOSITION, (PREVIEWABLE.contains(contentType) ? "inline" : "attachment")
            + "; filename=\"" + fileName + "\"")
        .header("X-Content-Type-Options", "nosniff")
        .body(new FileSystemResource(file));
  }

  private static final java.util.Set<String> PREVIEWABLE = java.util.Set.of(
      MediaType.IMAGE_JPEG_VALUE, MediaType.IMAGE_PNG_VALUE, MediaType.IMAGE_GIF_VALUE,
      "image/webp", MediaType.APPLICATION_PDF_VALUE);

  static String contentTypeOf(String fileName) {
    int dot = fileName.lastIndexOf('.');
    String extension = dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(java.util.Locale.ROOT);
    return switch (extension) {
      case "png" -> MediaType.IMAGE_PNG_VALUE;
      case "jpg", "jpeg" -> MediaType.IMAGE_JPEG_VALUE;
      case "gif" -> MediaType.IMAGE_GIF_VALUE;
      case "webp" -> "image/webp";
      case "pdf" -> MediaType.APPLICATION_PDF_VALUE;
      case "doc" -> "application/msword";
      case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
      default -> MediaType.APPLICATION_OCTET_STREAM_VALUE;
    };
  }

  private byte[] sign(String fileName, long expires) throws Exception {
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec(signingSecret, "HmacSHA256"));
    return mac.doFinal((fileName + "\n" + expires).getBytes(StandardCharsets.UTF_8));
  }

  private byte[] decode(String signature) {
    try { return Base64.getUrlDecoder().decode(signature); }
    catch (IllegalArgumentException exception) { return new byte[0]; }
  }
}
