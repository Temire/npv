package org.pario.npv.services;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.pario.npv.api.responses.UploadResponse;
import org.pario.npv.config.ReloadableSecrets;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {
  /** The Spring property the signing secret arrives as, from any provider. */
  static final String SIGNING_SECRET = "app.cdn.link-signing-secret";

  @Value("${app.cdn.url}")
  String fileFolderBaseUrl;

  @Value("${app.cdn.link-ttl-seconds:300}")
  long linkTtlSeconds;

  private final Path fileStorageLocation;

  /**
   * The link-signing secret is read through this holder at the moment a link is
   * signed, rather than captured into a field at injection time, so the secret
   * can be rotated without restarting this service. See {@link ReloadableSecrets}.
   */
  final ReloadableSecrets secrets;

  @Autowired
  public FileStorageService(Environment env, ReloadableSecrets secrets) {
    this.secrets = secrets;
    this.fileStorageLocation = Paths.get(env.getProperty("app.cdn.dir", System.getProperty("user.home") + "/.npv/cdn"))
        .toAbsolutePath().normalize();
    try {
      Files.createDirectories(this.fileStorageLocation);
      if (!Files.isWritable(this.fileStorageLocation)) throw new IOException("Storage directory is not writable");
    } catch (Exception ex) {
      throw new RuntimeException("Could not create the directory where the uploaded files will be stored.", ex);
    }
  }

  private String getFileExtension(String fileName) {
    if (fileName == null) return null;
    String[] fileNameParts = fileName.split("\\.");
    String extension = fileNameParts[fileNameParts.length - 1];
    return extension.matches("[A-Za-z0-9]+") ? extension : "bin";
  }

  public UploadResponse storeFile(MultipartFile file, String userId) {
    String fileName = userId + "_" + new Date().getTime() + "-file." + getFileExtension(file.getOriginalFilename());
    try {
      if (fileName.contains("..")) throw new RuntimeException("Sorry! Filename contains invalid path sequence " + fileName);
      Path targetLocation = this.fileStorageLocation.resolve(fileName);
      Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
      return UploadResponse.builder().fileName(fileName).fileUrl(createDownloadUrl(fileName)).uploadDate(new Date().toString()).build();
    } catch (IOException ex) {
      throw new RuntimeException("Could not store file " + fileName + ". Please try again!", ex);
    }
  }

  public String createDownloadUrl(String fileName) {
    if (fileName == null || !fileName.matches("[A-Za-z0-9_-]+\\.[A-Za-z0-9]+")) {
      throw new IllegalArgumentException("A valid stored file name is required.");
    }
    Path target = this.fileStorageLocation.resolve(fileName).normalize();
    if (!target.startsWith(this.fileStorageLocation) || !Files.isRegularFile(target)) {
      throw new IllegalArgumentException("The requested file was not found.");
    }
    long expires = System.currentTimeMillis() / 1000 + Math.max(1, Math.min(linkTtlSeconds, 600));
    return fileFolderBaseUrl.replaceAll("/+$", "") + "/" + fileName + "?expires=" + expires + "&signature=" + signDownload(fileName, expires);
  }
  /**
   * Signs with the secret in force at this instant, never with a retired one.
   * cdn-service keeps accepting the retired secret for its grace window, which
   * is what lets links already handed to a browser keep working across a
   * rotation; links minted from now on must use the new secret so that the old
   * one can actually be retired when the window closes.
   */
  private String signDownload(String fileName, long expires) {
    String linkSigningSecret = secrets.current(SIGNING_SECRET);
    if (linkSigningSecret == null || linkSigningSecret.length() < 32) {
      throw new IllegalStateException("CDN_LINK_SIGNING_SECRET must contain at least 32 characters.");
    }
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(linkSigningSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
      return Base64.getUrlEncoder().withoutPadding().encodeToString(
          mac.doFinal((fileName + "\n" + expires).getBytes(StandardCharsets.UTF_8)));
    } catch (Exception exception) {
      throw new IllegalStateException("Could not create a signed CDN download link.", exception);
    }
  }
}
