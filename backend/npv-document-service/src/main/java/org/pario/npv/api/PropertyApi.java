package org.pario.npv.api;

import lombok.RequiredArgsConstructor;
import org.pario.npv.api.mapper.RequestMapper;
import org.pario.npv.api.request.ApprovalRequest;
import org.pario.npv.api.request.DocumentRequest;
import org.pario.npv.api.request.PropertyRequest;
import org.pario.npv.api.request.VerificationRequest;
import org.pario.npv.api.response.DocumentResponse;
import org.pario.npv.api.response.PropertyAssetResponse;
import org.pario.npv.api.response.PropertyListResponse;
import org.pario.npv.api.response.PropertySubmissionResponse;
import org.pario.npv.api.response.PropertyMinimalResponse;
import org.pario.npv.api.response.PropertyVerificationResponse;
import org.pario.npv.exception.ItemNotFoundException;
import org.pario.npv.model.Certificate;
import org.pario.npv.model.Document;
import org.pario.npv.model.PropertyAsset;
import org.pario.npv.model.PropertyReviewEvent;
import org.pario.npv.model.enums.ApprovalStatus;
import org.pario.npv.model.enums.DocumentType;
import org.pario.npv.model.enums.PropertyTitle;
import org.pario.npv.repo.Documents;
import org.pario.npv.repo.Certificates;
import org.pario.npv.repo.PropertyAssets;
import org.pario.npv.client.user.UserServiceClient;
import org.pario.npv.service.PropertyService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

/*
 * Created by Temire - 14/05/2024 (13:39)
 */
@RestController
@RequestMapping("/api/v1/property")
@RequiredArgsConstructor
public class PropertyApi {


    private final PropertyService propertyService;
    private final Documents documents;
    private final UserServiceClient userServiceClient;
    private final PropertyAssets propertyAssets;
    private final Certificates certificates;
    private final org.pario.npv.service.CertificateContentService certificateContentService;


    @GetMapping("/approved")
    public ResponseEntity<Page<PropertyMinimalResponse>> getPropertyAssets(@RequestParam(defaultValue = "0") int pageNumber, @RequestParam(defaultValue = "20") int pageSize) {
        return propertyService.findPublicProperties(pageNumber, pageSize);
    }

    @GetMapping("")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Page<PropertyListResponse>> getAllPropertyAssets(@RequestParam(defaultValue = "0") int pageNumber, @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String query, @RequestParam(required = false) ApprovalStatus status) {
        return propertyService.getAllPropertyAssets(pageNumber, pageSize, query, status);
    }

    @GetMapping("/review-queue")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Page<PropertyListResponse>> getReviewQueue(
            @RequestParam(defaultValue = "PENDING") ApprovalStatus status,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "20") int pageSize) {
        if (status != ApprovalStatus.PENDING && status != ApprovalStatus.RESUBMITTED) {
            throw new IllegalArgumentException("The review queue supports PENDING or RESUBMITTED properties.");
        }
        return propertyService.getReviewQueue(status, pageNumber, pageSize);
    }
    @GetMapping("/document/asset/{assetId}")
    public ResponseEntity<List<DocumentResponse>> findDocumentsByAssetId(@PathVariable Long assetId, Authentication authentication, @RequestHeader("Authorization") String authorization) {
        PropertyAsset asset = propertyAssets.findById(assetId)
                .orElseThrow(() -> new ItemNotFoundException("No asset found with that id!!"));
        requireOwnerOrAdmin(asset.getUserId(), authentication, authorization);
        return propertyService.findDocumentsByAssetId(assetId);
    }

    @GetMapping("/document/{documentId}")
    public ResponseEntity<DocumentResponse> findDocumentbyDocumentId(@PathVariable Long documentId, Authentication authentication, @RequestHeader("Authorization") String authorization) {
        Document document = documents.findById(documentId)
                .orElseThrow(() -> new ItemNotFoundException("No document found with that id!!"));
        PropertyAsset asset = propertyAssets.findById(document.getPropertyAssetId())
                .orElseThrow(() -> new ItemNotFoundException("No asset found with that id!!"));
        requireOwnerOrAdmin(asset.getUserId(), authentication, authorization);
        return propertyService.findDocumentByDocumentId(documentId);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<Page<PropertyAsset>> getPropertyAssetByUserId(@PathVariable Long userId, @RequestParam(defaultValue = "0") int pageNumber, @RequestParam(defaultValue = "20") int pageSize, Authentication authentication, @RequestHeader("Authorization") String authorization) {
        return propertyService.findPropertyByUserId(resolveOwnerId(userId, authentication, authorization), pageNumber, pageSize);
    }

    @GetMapping("/user/approved/{userId}")
    public ResponseEntity<Page<PropertyAsset>> getApprovedPropertyAssetByUserId(@PathVariable Long userId, @RequestParam(defaultValue = "0") int pageNumber, @RequestParam(defaultValue = "20") int pageSize, Authentication authentication, @RequestHeader("Authorization") String authorization) {
        return propertyService.findApprovedPropertyByUserId(resolveOwnerId(userId, authentication, authorization), pageNumber, pageSize);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PropertyAsset> getPropertyAssetById(@PathVariable Long id, Authentication authentication, @RequestHeader("Authorization") String authorization) {
        PropertyAsset asset = propertyAssets.findById(id)
                .orElseThrow(() -> new ItemNotFoundException("No asset found with that id!!"));
        requireOwnerOrAdmin(asset.getUserId(), authentication, authorization);
        return propertyService.findAssetById(id);
    }

    @PostMapping("/document")
    public ResponseEntity<DocumentResponse> uploadDocument(@RequestBody DocumentRequest request, Authentication authentication, @RequestHeader("Authorization") String authorization) {
        PropertyAsset asset = propertyAssets.findById(request.getPropertyAssetId())
                .orElseThrow(() -> new ItemNotFoundException("No asset found with that id!!"));
        requireOwnerOrAdmin(asset.getUserId(), authentication, authorization);
        return  propertyService.saveDocument(request);
    }


    @PostMapping("")
    public ResponseEntity<PropertySubmissionResponse> savePropertyAsset(@RequestBody PropertyRequest propertyRequest,
            Authentication authentication, @RequestHeader("Authorization") String authorization) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new org.springframework.security.access.AccessDeniedException("Authentication is required.");
        }
        var user = userServiceClient.getUserByEmail(authentication.getName(), authorization);
        if (user == null || user.getId() == null) {
            throw new org.springframework.security.access.AccessDeniedException("A registered property owner is required.");
        }
        return propertyService.savePropertyAsset(propertyRequest, user.getId());
    }

    @PutMapping("/{id}/public-search-consent")
    public ResponseEntity<Void> setPublicSearchConsent(@PathVariable Long id,
            @RequestBody org.pario.npv.api.request.PublicSearchConsentRequest request,
            Authentication authentication, @RequestHeader("Authorization") String authorization) {
        PropertyAsset asset = propertyAssets.findById(id)
                .orElseThrow(() -> new ItemNotFoundException("No asset found with that id!!"));
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new org.springframework.security.access.AccessDeniedException("Authentication is required.");
        }
        var user = userServiceClient.getUserByEmail(authentication.getName(), authorization);
        if (user == null || user.getId() == null || user.getId() != asset.getUserId()) {
            throw new org.springframework.security.access.AccessDeniedException("Only the property owner can change public search consent.");
        }
        asset.setPublicSearchConsent(Boolean.TRUE.equals(request.getPublicSearchConsent()));
        propertyAssets.saveAndFlush(asset);
        // Consent is what makes an approved property findable, so the index follows it at once:
        // withdrawing consent must take the property out of search, not wait for a rebuild.
        propertyService.refreshSearchIndex(asset);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/resubmit/{propertyId}")
    public ResponseEntity<PropertySubmissionResponse> resubmitPropertyAsset(@RequestBody List<DocumentRequest> propertyDocuments,
            @PathVariable long propertyId, Authentication authentication, @RequestHeader("Authorization") String authorization) {
        PropertyAsset asset = propertyAssets.findById(propertyId)
                .orElseThrow(() -> new ItemNotFoundException("No asset found with that id!!"));
        requireOwnerOrAdmin(asset.getUserId(), authentication, authorization);
        return propertyService.resubmitPropertyAsset(propertyDocuments, propertyId);
    }

    @PostMapping("/approval")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Void> approvePropertyAsset(@RequestBody ApprovalRequest approvalRequest, @RequestHeader("Authorization") String authorization) {
        return propertyService.approvePropertyAsset(approvalRequest, authorization);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePropertyAsset(@PathVariable Long id, Authentication authentication, @RequestHeader("Authorization") String authorization) {
        PropertyAsset asset = propertyAssets.findById(id)
                .orElseThrow(() -> new ItemNotFoundException("No asset found with that id!!"));
        requireOwnerOrAdmin(asset.getUserId(), authentication, authorization);
        propertyService.deleteById(id);
        // A deleted property must stop being findable, not linger in the index.
        propertyService.removeFromSearchIndex(id);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    /**
     * Re-publishes every approved, consented property to the search index.
     *
     * <p>The admin repair path for an index that has fallen behind: a search outage at approval
     * time, or an index rebuilt from empty. Approval itself publishes, so this is not part of
     * normal operation.
     */
    @PostMapping("/search-index/rebuild")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<java.util.Map<String, Object>> rebuildSearchIndex(
            @RequestHeader("Authorization") String authorization) {
        int published = propertyService.rebuildSearchIndex(authorization);
        return ResponseEntity.ok(java.util.Map.of("published", published));
    }
    @DeleteMapping("/document/{documentId}")
    public ResponseEntity<Void> deleteDocument(@PathVariable Long documentId, Authentication authentication, @RequestHeader("Authorization") String authorization) {
        Document document = documents.findById(documentId)
                .orElseThrow(() -> new ItemNotFoundException("No document found with that id!!"));
        requirePropertyOwnerOrAdmin(document.getPropertyAssetId(), authentication, authorization);
        documents.deleteById(documentId);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    @GetMapping("/search")
    public ResponseEntity<Page<PropertyMinimalResponse>> searchPropertyAssets(
            @RequestParam(required = false) String lgaOrProvince,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) PropertyTitle propertyTitle,
            @RequestParam(defaultValue = "0") int pageNumber, @RequestParam(defaultValue = "20") int pageSize) {

        return propertyService.searchPropertiesMinimal(lgaOrProvince, city, state, country,
                null, propertyTitle, pageNumber, pageSize);
    }

    @GetMapping("/search/minimal")
    public ResponseEntity<Page<PropertyMinimalResponse>> searchPropertiesMinimal(
            @RequestParam(required = false) String lgaOrProvince,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) PropertyTitle propertyTitle,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "20") int pageSize) {

        return propertyService.searchPropertiesMinimal(lgaOrProvince, city, state, country, title, propertyTitle, pageNumber, pageSize);
    }

    @PostMapping("/verify")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PropertyVerificationResponse> verifyProperty (@RequestBody VerificationRequest request) {
        return propertyService.verifyProperty(request);
    }

    /**
     * The boundary of a saved property and the boundaries of the registered properties it
     * intersects, for the map shown to its owner and to a reviewer.
     */
    @GetMapping("/{id}/overlaps")
    public ResponseEntity<org.pario.npv.api.response.PropertyOverlapResponse> getPropertyOverlaps(
            @PathVariable Long id, Authentication authentication, @RequestHeader("Authorization") String authorization) {
        requirePropertyOwnerOrAdmin(id, authentication, authorization);
        return propertyService.findPropertyOverlaps(id, isAdmin(authentication));
    }

    @GetMapping("/certificate/all")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Page<Certificate>> findAllByOrderByIdDesc(@RequestParam(defaultValue = "0") int pageNumber, @RequestParam(defaultValue = "20") int pageSize) {
        return propertyService.findAllByOrderByIdDesc(pageNumber, pageSize);
    }

    @GetMapping("/user/certificate/{userId}")
    public ResponseEntity<Page<Certificate>> findByUserIdOrderByIdDesc(@PathVariable Long userId, @RequestParam(defaultValue = "0") int pageNumber, @RequestParam(defaultValue = "20") int pageSize, Authentication authentication, @RequestHeader("Authorization") String authorization) {
        return propertyService.findByUserIdOrderByIdDesc(resolveOwnerId(userId, authentication, authorization), pageNumber, pageSize);
    }

    @GetMapping("/{id}/review-history")
    public ResponseEntity<List<PropertyReviewEvent>> getReviewHistory(@PathVariable Long id, Authentication authentication, @RequestHeader("Authorization") String authorization) {
        PropertyAsset asset = propertyAssets.findById(id)
                .orElseThrow(() -> new ItemNotFoundException("No asset found with that id!!"));
        requireOwnerOrAdmin(asset.getUserId(), authentication, authorization);
        return ResponseEntity.ok(propertyService.getReviewHistory(id));
    }

    private Long resolveOwnerId(Long requestedUserId, Authentication authentication, String authorization) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new org.springframework.security.access.AccessDeniedException("Authentication is required.");
        }
        if (authentication.getAuthorities().stream().anyMatch(authority ->
                authority.getAuthority().equals("ROLE_ADMIN") || authority.getAuthority().equals("ROLE_SUPER_ADMIN"))) {
            return requestedUserId;
        }
        var user = userServiceClient.getUserByEmail(authentication.getName(), authorization);
        if (user == null || user.getId() == null || !user.getId().equals(requestedUserId)) {
            throw new org.springframework.security.access.AccessDeniedException("You cannot access another user's records.");
        }
        return user.getId();
    }

    private void requirePropertyOwnerOrAdmin(long propertyId, Authentication authentication, String authorization) {
        PropertyAsset asset = propertyAssets.findById(propertyId)
                .orElseThrow(() -> new ItemNotFoundException("No asset found with that id!!"));
        requireOwnerOrAdmin(asset.getUserId(), authentication, authorization);
    }

    private void requireOwnerOrAdmin(long ownerId, Authentication authentication, String authorization) {
        if (isAdmin(authentication)) return;
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new org.springframework.security.access.AccessDeniedException("Authentication is required.");
        }
        var user = userServiceClient.getUserByEmail(authentication.getName(), authorization);
        if (user == null || user.getId() == null || user.getId() != ownerId) {
            throw new org.springframework.security.access.AccessDeniedException("You cannot access another user's records.");
        }
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated() && authentication.getAuthorities().stream().anyMatch(authority ->
                authority.getAuthority().equals("ROLE_ADMIN") || authority.getAuthority().equals("ROLE_SUPER_ADMIN"));
    }

    @GetMapping("/certificate/{id}")
    public ResponseEntity<Certificate> findCertificateById(@PathVariable Long id, Authentication authentication, @RequestHeader("Authorization") String authorization) {
        Certificate certificate = certificates.findById(id)
                .orElseThrow(() -> new ItemNotFoundException("No certificate found with that id!!"));
        requireOwnerOrAdmin(certificate.getUserId(), authentication, authorization);
        return propertyService.findCertificateById(id);
    }

    /**
     * Checks a certificate someone has been handed.
     *
     * <p>Answers only what a holder of the certificate already has in front of them: the
     * claimant's name, the date it was registered, and whether the stamp code on it belongs to
     * this certificate. The property address and the parties stay private — a certificate
     * number must not become a way to read the register.
     */
    @GetMapping("/certificate/verify/{certificateNo}")
    public ResponseEntity<org.pario.npv.api.response.PublicCertificateResponse> findCertificateByCertificateNo(
            @PathVariable String certificateNo,
            @RequestParam(required = false) String code) {
        return certificates.findByCertificateNo(certificateNo)
                .map(certificate -> ResponseEntity.ok(org.pario.npv.api.response.PublicCertificateResponse.builder()
                        .claimantName(certificate.getOwner())
                        .certificateNo(certificate.getCertificateNo())
                        .registeredDate(certificate.getRegisteredDate())
                        .stampVerified(certificateContentService.codeMatches(certificate, code))
                        .build()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * The full certificate of submission for a property, as specified: the registration
     * statement, the unique title identification number, the documents that were submitted,
     * and the stamp code its barcode encodes.
     *
     * <p>Composed on the server so that what a customer downloads, what an admin sees and
     * anything printed from it are one document.
     */
    @GetMapping("/certificate/content/property/{propertyId}")
    public ResponseEntity<org.pario.npv.api.response.CertificateContentResponse> getCertificateContent(
            @PathVariable Long propertyId, Authentication authentication,
            @RequestHeader("Authorization") String authorization) {
        PropertyAsset asset = propertyAssets.findById(propertyId)
                .orElseThrow(() -> new ItemNotFoundException("No asset found with that id!!"));
        requireOwnerOrAdmin(asset.getUserId(), authentication, authorization);
        return ResponseEntity.ok(certificateContentService.byPropertyId(propertyId));
    }

    /**
     * The certificate of submission as a PDF on the base design template (PAR-4): the same
     * statement, documents and stamp code as {@code /certificate/content/property/{propertyId}},
     * with the stamp code also printed as a barcode. Owner or admin only, like the content.
     */
    @GetMapping(value = "/certificate/pdf/property/{propertyId}", produces = org.springframework.http.MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> getCertificatePdf(
            @PathVariable Long propertyId, Authentication authentication,
            @RequestHeader("Authorization") String authorization) {
        PropertyAsset asset = propertyAssets.findById(propertyId)
                .orElseThrow(() -> new ItemNotFoundException("No asset found with that id!!"));
        requireOwnerOrAdmin(asset.getUserId(), authentication, authorization);
        byte[] pdf = certificateContentService.pdfByPropertyId(propertyId);
        return ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.APPLICATION_PDF)
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                        org.springframework.http.ContentDisposition.attachment()
                                .filename("certificate-of-submission-" + propertyId + ".pdf").build().toString())
                .header(org.springframework.http.HttpHeaders.CACHE_CONTROL, "no-store")
                .body(pdf);
    }

    @GetMapping("/property/certificate/{propertyId}")
    public ResponseEntity<Certificate> findCertificateByPropertyId(
            @PathVariable Long propertyId, Authentication authentication, @RequestHeader("Authorization") String authorization) {
        PropertyAsset asset = propertyAssets.findById(propertyId)
                .orElseThrow(() -> new ItemNotFoundException("No asset found with that id!!"));
        requireOwnerOrAdmin(asset.getUserId(), authentication, authorization);
        return propertyService.findCertificateByPropertyId(propertyId);
    }

}
