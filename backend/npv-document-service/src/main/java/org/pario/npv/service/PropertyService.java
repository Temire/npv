package org.pario.npv.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
import org.pario.npv.api.response.PropertyOverlapResponse;
import org.pario.npv.api.response.PropertyVerificationResponse;
import org.pario.npv.client.user.User;
import org.pario.npv.client.user.UserServiceClient;
import org.pario.npv.exception.ItemNotFoundException;
import org.pario.npv.model.*;
import org.pario.npv.model.enums.ApprovalStatus;
import org.pario.npv.model.enums.DocumentType;
import org.pario.npv.model.enums.PropertyTitle;
import org.pario.npv.repo.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.pario.npv.client.search.SearchIndexClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.*;

/*
 * Created by Temire - 14/05/2024 (23:50)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PropertyService {
    private final PropertyAssets propertyAssets;
    private final Documents documents;
    private final Certificates certificates;
    private final CoordinatesRepo coordinatesRepo;
    private final GeomData geomData;
    private final CoordinatesService coordinatesService;
    private final UserServiceClient userServiceClient;
    private final NotificationService notificationService;
    private final PropertyReviewEvents propertyReviewEvents;
    /** Publishes approved properties to search; see {@link #publishToSearchIndex}. */
    private final SearchIndexClient searchIndexClient;
    /** Which stamp key newly issued certificates are stamped with and record. */
    private final CertificateStampKeys stampKeys;

    @Transactional
    public ResponseEntity<PropertySubmissionResponse> savePropertyAsset(PropertyRequest request, long ownerUserId) {
        PropertySubmissionRequirements.validateProperty(request);
        PropertySubmissionRequirements.validateDocuments(request.getDocuments());
        PropertySubmissionRequirements.validateAgentAffidavit(request.getUploadedBy(), request.getDocuments());
        PropertyAsset asset = RequestMapper.INSTANCE.toPropertyAsset(request);
        asset.setUserId(ownerUserId);
        asset.setApprovalStatus(ApprovalStatus.PENDING);
        PropertyAsset savedAsset = propertyAssets.saveAndFlush(asset);
        recordReviewEvent(savedAsset, ApprovalStatus.PENDING, "Submission received");
        List<Document> docs = new ArrayList<>();
        for (DocumentRequest document : request.getDocuments()) {
            Document doc = RequestMapper.INSTANCE.toDocument(document);
            doc.setPropertyAssetId(savedAsset.getId());
            var savedDocument = documents.saveAndFlush(doc);
            docs.add(savedDocument);
            List<Coordinates> coordinates;
            if (DocumentType.SURVEY_PLAN.equals(document.getDocumentType())) {
                coordinates = coordinatesService.convertUTMPolygon(document.getEasting(), document.getNorthing(), document.getZone(), document.getSideData(), savedDocument.getId());
                coordinatesRepo.saveAllAndFlush(coordinates);
            }
        }
        return ResponseEntity.ok(PropertySubmissionResponse.of(savedAsset));
    }

    public ResponseEntity<Page<PropertyAssetResponse>> getPropertyAssets(int pageNumber, int pageSize ) {
        Page<PropertyAsset> assets = propertyAssets.findByApprovalStatus(ApprovalStatus.APPROVED , PageRequest.of(pageNumber, pageSize));
        List<PropertyAssetResponse> assetResponseList = new ArrayList<>();
        int totalElements = propertyAssets.countFirstBy();
        List<Document> docs;
        for(PropertyAsset asset : assets) {
            docs = documents.findByPropertyAssetId(asset.getId());
            var assetResponse = PropertyAssetResponse.builder()
                    .propertyAsset(asset)
                    .documents(convertDocToResponse(docs)).build();
            assetResponseList.add(assetResponse);
        }
        return ResponseEntity.ok(new PageImpl<>(assetResponseList, PageRequest.of(pageNumber, pageSize), totalElements));
    }

    public ResponseEntity<Page<PropertyListResponse>> getAllPropertyAssets(int pageNumber, int pageSize) {
        return getAllPropertyAssets(pageNumber, pageSize, null, null);
    }

    public ResponseEntity<Page<PropertyListResponse>> getAllPropertyAssets(int pageNumber, int pageSize, String query, ApprovalStatus status) {
        var filters = org.pario.npv.repo.ListFilters.<PropertyAsset>text(query, "title", "uploaderName")
                .and(org.pario.npv.repo.ListFilters.equal("approvalStatus", status));
        var assets = propertyAssets.findAll(filters, PageRequest.of(pageNumber, pageSize, org.springframework.data.domain.Sort.by("id").descending()));
        return ResponseEntity.ok(assets.map(asset -> PropertyListResponse.of(asset,
                documents.findByPropertyAssetId(asset.getId()))));
    }

    public ResponseEntity<Page<PropertyListResponse>> getReviewQueue(ApprovalStatus status, int pageNumber, int pageSize) {
        var assets = propertyAssets.findByApprovalStatus(status, PageRequest.of(pageNumber, pageSize));
        return ResponseEntity.ok(assets.map(asset -> PropertyListResponse.of(asset,
                documents.findByPropertyAssetId(asset.getId()))));
    }
    @Transactional
    public ResponseEntity<PropertySubmissionResponse> resubmitPropertyAsset(List<DocumentRequest> propertyDocuments, long propertyId) {
        Optional<PropertyAsset> propertyAssetOptional = propertyAssets.findForUpdateById(propertyId);
        PropertyAsset asset = propertyAssetOptional.orElseThrow(() -> new ItemNotFoundException("No asset found with that id!!"));
        PropertyReviewTransitions.validateResubmission(
                asset.getApprovalStatus(), asset.getDocumentsToResubmit(), propertyDocuments);
        asset.setApprovalStatus(ApprovalStatus.RESUBMITTED);
        asset.setDocumentsToResubmit(new ArrayList<>());
        asset.setRejectionReason("");
        PropertyAsset savedAsset = propertyAssets.saveAndFlush(asset);
        recordReviewEvent(savedAsset, ApprovalStatus.RESUBMITTED, "Updated documents submitted for review");
        List<Document> docs = new ArrayList<>();
        for (DocumentRequest document : propertyDocuments) {
            Document doc = RequestMapper.INSTANCE.toDocument(document);
            doc.setPropertyAssetId(savedAsset.getId());
            var savedDocument = documents.saveAndFlush(doc);
            docs.add(savedDocument);
            List<Coordinates> coordinates;
            if (DocumentType.SURVEY_PLAN.equals(document.getDocumentType())) {
                coordinates = coordinatesService.convertUTMPolygon(document.getEasting(), document.getNorthing(), document.getZone(), document.getSideData(), savedDocument.getId());
                coordinatesRepo.saveAllAndFlush(coordinates);
            }
        }
        return ResponseEntity.ok(PropertySubmissionResponse.of(savedAsset));
    }

    public ResponseEntity<Page<PropertyAsset>> findPropertyByUserId(long userId, int pageNumber, int pageSize) {
        Page<PropertyAsset> assets = propertyAssets.findByUserId(userId, PageRequest.of(pageNumber, pageSize));
        return new ResponseEntity<>(assets, HttpStatus.OK);
    }

    public ResponseEntity<Page<PropertyAsset>> findApprovedPropertyByUserId(long userId, int pageNumber, int pageSize) {
        Page<PropertyAsset> assets = propertyAssets.findByUserIdAndApprovalStatus(userId, ApprovalStatus.APPROVED, PageRequest.of(pageNumber, pageSize));
        return new ResponseEntity<>(assets, HttpStatus.OK);
    }

    public ResponseEntity<PropertyAsset> findAssetById(long id) {
        Optional<PropertyAsset> propertyAssetOptional = propertyAssets.findById(id);
        return propertyAssetOptional.map(asset -> new ResponseEntity<>(asset, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    public void deleteById(long id) {
        propertyAssets.deleteById(id);
    }

    public ResponseEntity<DocumentResponse> findDocumentByDocumentId(long documentId) {
        Optional<Document> propertyAssetOptional = documents.findById(documentId);
        var document = propertyAssetOptional.orElseThrow(() -> new ItemNotFoundException("No document found with that id!!"));
        List<Coordinates> coordinates = new ArrayList<>();
        if (DocumentType.SURVEY_PLAN.equals(document.getDocumentType())) {
            coordinates = coordinatesRepo.findByDocumentId(documentId);
        }
        var response = DocumentResponse.builder().document(document).coordinates(coordinates).build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @Transactional
    public ResponseEntity<DocumentResponse> saveDocument(DocumentRequest request) {
        if (DocumentType.SURVEY_PLAN.equals(request.getDocumentType()) &&
                (request.getSideData().isEmpty() || request.getSideData().size() < 3 ||
                        request.getEasting() == 0 ||
                        request.getNorthing() == 0)) {
            throw new IllegalArgumentException("Incomplete parameters for SURVEY PLAN document!");
        }

        List<Coordinates> coordinates = new ArrayList<>();

        Document document = new Document();
        document.setPropertyAssetId(request.getPropertyAssetId());
        document.setDocumentType(request.getDocumentType());
        document.setDocumentUrl(request.getDocumentUrl());
        Document savedDocument = documents.save(document);

        if (DocumentType.SURVEY_PLAN.equals(request.getDocumentType())) {
            coordinates = coordinatesService.convertUTMPolygon(request.getEasting(), request.getNorthing(), request.getZone(), request.getSideData(), savedDocument.getId());
            coordinatesRepo.saveAllAndFlush(coordinates);
            var geomDataWkt = coordinatesService.toPolygonWkt(coordinates);

            GeomDatum geomDatum = new GeomDatum();
            geomDatum.setDocumentId(savedDocument.getId());
            geomData.save(geomDatum);
            geomData.insertGeom(savedDocument.getId(), geomDataWkt);
        }

        var response = DocumentResponse.builder().document(savedDocument).coordinates(coordinates).build();
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    public ResponseEntity<PropertyVerificationResponse> verifyProperty(VerificationRequest request){
        if (request.getSideData().isEmpty() || request.getSideData().size() < 3 ||
             request.getEasting() == 0 ||
             request.getNorthing() == 0) {
            throw new IllegalArgumentException("Incomplete parameters for SURVEY PLAN document!");
        }

        List<Coordinates> coordinates = new ArrayList<>();
        List<List<Coordinates>> overlapCoordinates = new ArrayList<>();

        coordinates = coordinatesService.convertUTMPolygon(request.getEasting(), request.getNorthing(), request.getZone(), request.getSideData(), 0l);

        var overlaps = findOverlaps(coordinates);
        if(!overlaps.isEmpty()) {
            for (GeomDatum datum : overlaps) {
                List<Coordinates> coords = coordinatesRepo.findByDocumentId(datum.getDocumentId());
                overlapCoordinates.add(coords);
            }
        }

        return ResponseEntity.ok(PropertyVerificationResponse.builder()
                        .message("%s overlaps found with submitted interest".formatted(overlaps.size()))
                        .searchCoordinates(coordinates)
                        .overlapCoordinates(overlapCoordinates)
                .build());

    }

    /**
     * Answers the survey boundary of a saved property and the boundaries it intersects.
     *
     * <p>The overlap check runs against stored geometry, so the property's own documents have to
     * be excluded: a saved polygon always intersects itself. Identity of the other parcel is
     * filled in only when the caller is a reviewer.
     */
    public ResponseEntity<PropertyOverlapResponse> findPropertyOverlaps(long propertyId, boolean includeIdentity) {
        PropertyAsset asset = propertyAssets.findById(propertyId)
                .orElseThrow(() -> new ItemNotFoundException("No asset found with that id!!"));
        List<Document> propertyDocuments = documents.findByPropertyAssetId(propertyId);
        Set<Long> ownDocumentIds = new HashSet<>();
        List<Coordinates> boundary = new ArrayList<>();
        for (Document document : propertyDocuments) {
            ownDocumentIds.add(document.getId());
            if (DocumentType.SURVEY_PLAN.equals(document.getDocumentType()) && boundary.size() < 3) {
                List<Coordinates> coordinates = coordinatesRepo.findByDocumentId(document.getId());
                if (coordinates.size() >= 3) boundary = coordinates;
            }
        }

        if (boundary.size() < 3) {
            return ResponseEntity.ok(PropertyOverlapResponse.builder()
                    .propertyId(asset.getId())
                    .message("This property has no survey coordinates, so its boundary cannot be mapped.")
                    .propertyCoordinates(List.of())
                    .overlaps(List.of())
                    .build());
        }

        List<PropertyOverlapResponse.Overlap> overlaps = new ArrayList<>();
        for (GeomDatum datum : findOverlaps(boundary)) {
            if (ownDocumentIds.contains(datum.getDocumentId())) continue;
            Optional<Document> neighbourDocument = documents.findById(datum.getDocumentId());
            if (neighbourDocument.isEmpty() || neighbourDocument.get().getPropertyAssetId() == propertyId) continue;
            List<Coordinates> coordinates = coordinatesRepo.findByDocumentId(datum.getDocumentId());
            if (coordinates.size() < 3) continue;
            PropertyOverlapResponse.Overlap.OverlapBuilder overlap = PropertyOverlapResponse.Overlap.builder()
                    .coordinates(PropertyOverlapResponse.Point.of(coordinates));
            if (includeIdentity) {
                long neighbourPropertyId = neighbourDocument.get().getPropertyAssetId();
                overlap.propertyId(neighbourPropertyId);
                propertyAssets.findById(neighbourPropertyId).ifPresent(neighbour -> overlap
                        .title(neighbour.getTitle())
                        .approvalStatus(neighbour.getApprovalStatus() == null ? null : neighbour.getApprovalStatus().name()));
            }
            overlaps.add(overlap.build());
        }

        return ResponseEntity.ok(PropertyOverlapResponse.builder()
                .propertyId(asset.getId())
                .message(overlaps.isEmpty()
                        ? "No overlap found with another registered property."
                        : "%s overlap(s) found with already registered properties.".formatted(overlaps.size()))
                .propertyCoordinates(PropertyOverlapResponse.Point.of(boundary))
                .overlaps(overlaps)
                .build());
    }

    public List<GeomDatum> findOverlaps(List<Coordinates> inputCoords) {

        if (inputCoords.size() < 3) {
            throw new IllegalArgumentException("Polygon requires at least 3 points");
        }

        String wkt = coordinatesService.toPolygonWkt(inputCoords);

        return geomData.findOverlapping(wkt);
    }

    public ResponseEntity<List<DocumentResponse>> findDocumentsByAssetId(long assetId) {
        List<Document> docs = documents.findByPropertyAssetId(assetId);
        return ResponseEntity.ok(convertDocToResponse(docs));
    }

    @Transactional
    public ResponseEntity<Void> approvePropertyAsset(ApprovalRequest request, String authorization) {
        Optional<PropertyAsset> propertyAssetOptional = propertyAssets.findForUpdateById(request.getPropertyId());
        PropertyAsset asset = propertyAssetOptional.orElseThrow(() -> new ItemNotFoundException("No asset found with that id!!"));
        if (ApprovalStatus.APPROVED.equals(request.getStatus())
                && ApprovalStatus.APPROVED.equals(asset.getApprovalStatus())
                && certificates.findByPropertyId(request.getPropertyId()).isPresent()) {
            return ResponseEntity.ok().build();
        }
        PropertyReviewTransitions.validateReview(asset.getApprovalStatus(), request);
        User user = userServiceClient.getUser(asset.getUserId(), authorization);
        Certificate submissionCertificate = null;
        String rejectionReason = request.getRejectionReason();
        if (ApprovalStatus.APPROVED.equals(request.getStatus())) {
            if(Objects.nonNull(asset.getDocumentsToResubmit())&& !asset.getDocumentsToResubmit().isEmpty()) {
                asset.getDocumentsToResubmit().clear();
            }
            rejectionReason = "";
            submissionCertificate = new Certificate();
            submissionCertificate.setUserId(asset.getUserId());
            submissionCertificate.setPropertyId(request.getPropertyId());
            submissionCertificate.setOwner(asset.getBuyerFirstName() + " " + asset.getBuyerLastName());
            // The certificate is specified to name the uploader. uploadedBy holds their
            // relationship to the parties ("Buyer", "Agent"), which read as "registered by
            // Buyer" on the certificate; the uploader's name is in uploaderName.
            submissionCertificate.setRegisteredBy(
                    asset.getUploaderName() != null && !asset.getUploaderName().isBlank()
                            ? asset.getUploaderName().trim()
                            : asset.getUploadedBy());
            submissionCertificate.setRegisteredDate(LocalDateTime.now());
            submissionCertificate.setLocation(asset.getPropertyAddress());
            submissionCertificate.setCertificateNo(generateUniqueCertificateNo());
            // Record which stamp key this certificate was issued under, so its code
            // still verifies after that key has been replaced for new issuance.
            // See CertificateStampKeys.
            submissionCertificate.setStampKeyId(stampKeys.activeKeyId());
        }
        if (ApprovalStatus.RESUBMISSION_REQUESTED.equals(request.getStatus())) {
            asset.setDocumentsToResubmit(request.getPropertyDocuments());
            asset.setRejectionReason(request.getRejectionReason());
        }
        if (ApprovalStatus.REJECTED.equals(request.getStatus())) {
            if(Objects.nonNull(asset.getDocumentsToResubmit())&& !asset.getDocumentsToResubmit().isEmpty()) {
                asset.getDocumentsToResubmit().clear();
            }
            asset.setRejectionReason(request.getRejectionReason());
        }asset.setApprovalStatus(request.getStatus());
        if(Objects.nonNull(submissionCertificate)){
            certificates.saveAndFlush(submissionCertificate);
        }
        propertyAssets.saveAndFlush(asset);
        recordReviewEvent(asset, request.getStatus(), rejectionReason);
        notificationService.notifyUser(request.getStatus(), asset.getPropertyAddress(), user.getEmail(), rejectionReason);
        publishToSearchIndex(asset, submissionCertificate, authorization);
        return ResponseEntity.ok().build();
    }

    /**
     * Makes the approval decision visible to search, or takes the property back out.
     *
     * <p>Approval is the point at which a property becomes something a buyer may pay to find,
     * so approval is what publishes it. Until this existed, nothing put properties into the
     * index and a paid search could only return nothing.
     *
     * <p>Published only with the owner's public-search consent, and withdrawn again on any
     * decision that is not an approval. Indexing cannot fail the approval: the admin has
     * decided and the customer has been told, so a search outage is logged and left to the
     * admin re-index to repair.
     */
    private void publishToSearchIndex(PropertyAsset asset, Certificate certificate, String authorization) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            // Only publish a decision that actually stuck. Writing inside the transaction would
            // leave a property searchable after a rollback — findable, but not approved.
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    writeSearchIndex(asset, certificate, authorization);
                }
            });
            return;
        }
        writeSearchIndex(asset, certificate, authorization);
    }

    private void writeSearchIndex(PropertyAsset asset, Certificate certificate, String authorization) {
        try {
            if (ApprovalStatus.APPROVED.equals(asset.getApprovalStatus()) && asset.isPublicSearchConsent()) {
                Certificate issued = certificate != null ? certificate
                        : certificates.findByPropertyId(asset.getId()).orElse(null);
                searchIndexClient.index(asset, issued, authorization);
            } else {
                searchIndexClient.remove(asset.getId(), authorization);
            }
        } catch (RuntimeException unexpected) {
            log.error("Search index update for property {} failed unexpectedly", asset.getId(), unexpected);
        }
    }

    /**
     * Brings the search index back in line with the records, for one property.
     *
     * <p>Used when a property owner changes public search consent or deletes a property — the
     * owner's decision, but not something the owner has the privilege to write to the index —
     * and as the repair path when an approval-time index write failed.
     */
    public void refreshSearchIndex(PropertyAsset asset) {
        publishToSearchIndex(asset, null, null);
    }

    /** Takes a deleted property out of the index. */
    public void removeFromSearchIndex(long propertyId) {
        try {
            searchIndexClient.remove(propertyId, null);
        } catch (RuntimeException unexpected) {
            log.error("Search index removal for property {} failed unexpectedly", propertyId, unexpected);
        }
    }

    /**
     * Re-publishes every approved, consented property and withdraws the rest.
     *
     * <p>The admin repair for an index that has fallen behind — after a search outage, or after
     * the index was rebuilt from scratch. Reports how many properties were published.
     */
    public int rebuildSearchIndex(String authorization) {
        int published = 0;
        for (PropertyAsset asset : propertyAssets.findAll()) {
            if (ApprovalStatus.APPROVED.equals(asset.getApprovalStatus()) && asset.isPublicSearchConsent()) {
                if (searchIndexClient.index(asset, certificates.findByPropertyId(asset.getId()).orElse(null),
                        authorization)) {
                    published++;
                }
            } else {
                searchIndexClient.remove(asset.getId(), authorization);
            }
        }
        log.info("Search index rebuild published {} approved properties", published);
        return published;
    }

    public List<PropertyReviewEvent> getReviewHistory(long propertyId) {
        return propertyReviewEvents.findByPropertyIdOrderByCreatedAtDesc(propertyId);
    }

    private void recordReviewEvent(PropertyAsset asset, ApprovalStatus status, String reason) {
        PropertyReviewEvent event = new PropertyReviewEvent();
        event.setPropertyId(asset.getId());
        event.setOwnerId(asset.getUserId());
        event.setStatus(status);
        event.setReason(reason);
        event.setPropertyAddress(asset.getPropertyAddress());
        event.setCreatedAt(LocalDateTime.now());
        propertyReviewEvents.save(event);
    }

    public List<DocumentResponse> convertDocToResponse(List<Document> docs){
        List<DocumentResponse> documentResponses = new ArrayList<>();
        for(Document doc : docs){
            var documentResponse = DocumentResponse.builder().document(doc).build();
            List<Coordinates> coordinates;
            if (DocumentType.SURVEY_PLAN.equals(doc.getDocumentType())) {
                coordinates = coordinatesRepo.findByDocumentId(doc.getId());
                documentResponse = documentResponse.toBuilder().coordinates(coordinates).build();
            }
            documentResponses.add(documentResponse);
        }
        return documentResponses;
    }

    public ResponseEntity<Page<PropertyAsset>> searchPropertyAssets(String lgaOrProvince, String city, String state, String country, PropertyTitle propertyTitle, int pageSize, int pageNumber){
        var propertyAsset = propertyAssets.findBySearchParams(lgaOrProvince, city, state, country, propertyTitle, PageRequest.of(pageNumber, pageSize));
        return ResponseEntity.ok(propertyAsset);
    }

    public ResponseEntity<Page<Certificate>> findAllByOrderByIdDesc(int pageNumber, int pageSize) {
        Page<Certificate> assets = certificates.findAll(PageRequest.of(pageNumber, pageSize));
        return new ResponseEntity<>(assets, HttpStatus.OK);
    }

    public ResponseEntity<Certificate> findCertificateById(long id) {
        Optional<Certificate> propertyAssetOptional = certificates.findById(id);
        return propertyAssetOptional.map(asset -> new ResponseEntity<>(asset, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    public ResponseEntity<Page<Certificate>> findByUserIdOrderByIdDesc(long userId, int pageNumber, int pageSize) {
        Page<Certificate> assets = certificates.findByUserIdOrderByIdDesc(userId, PageRequest.of(pageNumber, pageSize));
        return new ResponseEntity<>(assets, HttpStatus.OK);
    }

    public ResponseEntity<Certificate> findCertificateByCertificateNo(String certificateNo) {
        Optional<Certificate> propertyAssetOptional = certificates.findByCertificateNo(certificateNo);
        return propertyAssetOptional.map(asset -> new ResponseEntity<>(asset, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    public ResponseEntity<Certificate> findCertificateByPropertyId(long propertyId) {
        Optional<Certificate> propertyAssetOptional = certificates.findByPropertyId(propertyId);
        return propertyAssetOptional.map(asset -> new ResponseEntity<>(asset, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }


    private String generateUniqueCertificateNo() {
        String certificateNo;
        do {
            certificateNo = generateCertificateNo();
        } while (isCertificateNoExists(certificateNo));
        return certificateNo;
    }

    private String generateCertificateNo() {
        String prefix = "NPV-";
        String datePart = new SimpleDateFormat("yyyyMMdd").format(new Date());
        String randomPart = generateRandomAlphanumeric();
        return prefix + datePart + "-" + randomPart;
    }

    private boolean isCertificateNoExists(String certificateNo) {
        return certificates.existsByCertificateNo(certificateNo);
    }

    private String generateRandomAlphanumeric() {
        String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        Random random = new Random();
        StringBuilder sb = new StringBuilder(8);
        for (int i = 0; i < 8; i++) {
            sb.append(characters.charAt(random.nextInt(characters.length())));
        }
        return sb.toString();
    }

    public ResponseEntity<Page<PropertyMinimalResponse>> searchPropertiesMinimal(
            String lgaOrProvince, String city, String state, String country, String title,
            PropertyTitle propertyTitle,
            int pageNumber, int pageSize) {
        Page<PropertyAsset> assets = propertyAssets.searchMinimalProperties(
                ApprovalStatus.APPROVED,
                lgaOrProvince,
                city,
                state,
                country,
                title,
                propertyTitle,
                PageRequest.of(pageNumber, pageSize)
        );

        Page<PropertyMinimalResponse> minimalResponses = assets.map(asset ->
                PropertyMinimalResponse.builder()
                        .city(asset.getCity())
                        .lgaOrProvince(asset.getLgaOrProvince())
                        .build()
        );

        return ResponseEntity.ok(minimalResponses);
    }

    public ResponseEntity<Page<PropertyMinimalResponse>> findPublicProperties(int pageNumber, int pageSize) {
        return searchPropertiesMinimal(null, null, null, null, null, null, pageNumber, pageSize);
    }
}
