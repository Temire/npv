package org.pario.npv.api;

import lombok.RequiredArgsConstructor;
import org.pario.npv.api.mapper.RequestMapper;
import org.pario.npv.api.request.ApprovalRequest;
import org.pario.npv.api.request.DocumentRequest;
import org.pario.npv.api.request.PropertyRequest;
import org.pario.npv.api.request.VerificationRequest;
import org.pario.npv.api.response.DocumentResponse;
import org.pario.npv.api.response.PropertyAssetResponse;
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


    @GetMapping("/approved")
    public ResponseEntity<Page<PropertyMinimalResponse>> getPropertyAssets(@RequestParam(defaultValue = "0") int pageNumber, @RequestParam(defaultValue = "20") int pageSize) {
        return propertyService.findPublicProperties(pageNumber, pageSize);
    }

    @GetMapping("")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Page<PropertyAssetResponse>> getAllPropertyAssets(@RequestParam(defaultValue = "0") int pageNumber, @RequestParam(defaultValue = "20") int pageSize) {
        return propertyService.getAllPropertyAssets(pageNumber, pageSize );
    }

    @GetMapping("/review-queue")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Page<PropertyAssetResponse>> getReviewQueue(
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
    public ResponseEntity<PropertyAssetResponse> savePropertyAsset(@RequestBody PropertyRequest propertyRequest,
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
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/resubmit/{propertyId}")
    public ResponseEntity<PropertyAssetResponse> resubmitPropertyAsset(@RequestBody List<DocumentRequest> propertyDocuments,
            @PathVariable long propertyId, Authentication authentication, @RequestHeader("Authorization") String authorization) {
        PropertyAsset asset = propertyAssets.findById(propertyId)
                .orElseThrow(() -> new ItemNotFoundException("No asset found with that id!!"));
        requireOwnerOrAdmin(asset.getUserId(), authentication, authorization);
        return propertyService.resubmitPropertyAsset(propertyDocuments, propertyId);
    }

    @PostMapping("/approval")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Void> approvePropertyAsset(@RequestBody ApprovalRequest approvalRequest) {
        return propertyService.approvePropertyAsset(approvalRequest);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePropertyAsset(@PathVariable Long id, Authentication authentication, @RequestHeader("Authorization") String authorization) {
        PropertyAsset asset = propertyAssets.findById(id)
                .orElseThrow(() -> new ItemNotFoundException("No asset found with that id!!"));
        requireOwnerOrAdmin(asset.getUserId(), authentication, authorization);
        propertyService.deleteById(id);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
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

        return propertyService.searchPropertiesMinimal(lgaOrProvince, city, null, null,
                propertyTitle == null ? null : propertyTitle.name(), pageNumber, pageSize);
    }

    @GetMapping("/search/minimal")
    public ResponseEntity<Page<PropertyMinimalResponse>> searchPropertiesMinimal(
            @RequestParam(required = false) String lgaOrProvince,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) String title,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "20") int pageSize) {

        return propertyService.searchPropertiesMinimal(lgaOrProvince, city, state, country, title, pageNumber, pageSize);
    }

    @PostMapping("/verify")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PropertyVerificationResponse> verifyProperty (@RequestBody VerificationRequest request) {
        return propertyService.verifyProperty(request);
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

    @GetMapping("/certificate/verify/{certificateNo}")
    public ResponseEntity<org.pario.npv.api.response.PublicCertificateResponse> findCertificateByCertificateNo(@PathVariable String certificateNo) {
        return certificates.findByCertificateNo(certificateNo)
                .map(certificate -> ResponseEntity.ok(org.pario.npv.api.response.PublicCertificateResponse.builder()
                        .claimantName(certificate.getOwner()).build()))
                .orElseGet(() -> ResponseEntity.notFound().build());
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

