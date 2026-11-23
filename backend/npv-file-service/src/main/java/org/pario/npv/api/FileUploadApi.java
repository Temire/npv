package org.pario.npv.api;

import lombok.RequiredArgsConstructor;
import org.pario.npv.api.responses.UploadResponse;
import org.pario.npv.services.FileStorageService;
import org.pario.npv.client.user.UserServiceClient;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
public class FileUploadApi {

  private final FileStorageService fileStorageService;
  private final UserServiceClient userServiceClient;

  @PostMapping("/download-link")
  public ResponseEntity<DownloadLinkResponse> createDownloadLink(
      @RequestParam String fileName, @RequestHeader("Authorization") String authorization,
      Authentication authentication) {
      if (authentication == null || !authentication.isAuthenticated()
              || authentication instanceof AnonymousAuthenticationToken
              || !(authentication.getPrincipal() instanceof String subject) || subject.isBlank()) {
          throw new AccessDeniedException("Authentication is required to access files.");
      }
      boolean admin = authentication.getAuthorities().stream()
              .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN")
                      || authority.getAuthority().equals("ROLE_SUPER_ADMIN"));
      if (!admin) {
          var user = userServiceClient.getUserByEmail(subject, authorization);
          if (user == null || user.id() == null || fileName == null
                  || !fileName.startsWith(user.id() + "_")) {
              throw new AccessDeniedException("The requested file is not owned by this account.");
          }
      }
      return ResponseEntity.ok(new DownloadLinkResponse(fileName, fileStorageService.createDownloadUrl(fileName)));
  }

  public record DownloadLinkResponse(String fileName, String fileUrl) { }
  @PostMapping("/upload")
  public ResponseEntity<UploadResponse> uploadFile(@RequestParam(name = "file", required = false) MultipartFile file,
      @RequestHeader("Authorization") String authorization, Authentication authentication) {
      if (authentication == null || !authentication.isAuthenticated()
              || authentication instanceof AnonymousAuthenticationToken
              || !(authentication.getPrincipal() instanceof String subject) || subject.isBlank()) {
          throw new AccessDeniedException("Authentication is required to upload files.");
      }
      var user = userServiceClient.getUserByEmail(subject, authorization);
      if (user == null || user.id() == null) {
          throw new AccessDeniedException("The authenticated account could not be resolved.");
      }
      var uploadResponse = fileStorageService.storeFile(file, String.valueOf(user.id()));

      return ResponseEntity.ok().body(uploadResponse);
  }
}
