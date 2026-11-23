package org.pario.npv.service;

import org.pario.npv.api.request.ApprovalRequest;
import org.pario.npv.api.request.DocumentRequest;
import org.pario.npv.model.enums.ApprovalStatus;
import org.pario.npv.model.enums.DocumentType;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Validates the property review lifecycle before any state or document changes are persisted. */
final class PropertyReviewTransitions {
    private PropertyReviewTransitions() {}

    static void validateReview(ApprovalStatus currentStatus, ApprovalRequest request) {
        if (request == null || request.getStatus() == null) {
            throw new IllegalArgumentException("A review decision is required.");
        }
        if (currentStatus != ApprovalStatus.PENDING && currentStatus != ApprovalStatus.RESUBMITTED) {
            throw new IllegalArgumentException("Only pending or resubmitted properties can be reviewed.");
        }
        if (request.getStatus() != ApprovalStatus.APPROVED
                && request.getStatus() != ApprovalStatus.REJECTED
                && request.getStatus() != ApprovalStatus.RESUBMISSION_REQUESTED) {
            throw new IllegalArgumentException("The requested review decision is not valid.");
        }
        if (request.getStatus() == ApprovalStatus.REJECTED
                || request.getStatus() == ApprovalStatus.RESUBMISSION_REQUESTED) {
            if (request.getRejectionReason() == null || request.getRejectionReason().isBlank()) {
                throw new IllegalArgumentException("A reason is required for rejection or requested corrections.");
            }
        }
        if (request.getStatus() == ApprovalStatus.RESUBMISSION_REQUESTED
                && (request.getPropertyDocuments() == null || request.getPropertyDocuments().isEmpty())) {
            throw new IllegalArgumentException("Select at least one document that needs correction.");
        }
    }

    static void validateResubmission(
            ApprovalStatus currentStatus,
            List<DocumentType> requestedTypes,
            List<DocumentRequest> documents) {
        if (currentStatus != ApprovalStatus.RESUBMISSION_REQUESTED) {
            throw new IllegalArgumentException("Documents can only be resubmitted after corrections are requested.");
        }
        if (requestedTypes == null || requestedTypes.isEmpty() || documents == null || documents.isEmpty()) {
            throw new IllegalArgumentException("Upload each document requested for correction.");
        }
        if (requestedTypes.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("The correction request contains an invalid document type.");
        }

        Set<DocumentType> requested = EnumSet.copyOf(requestedTypes);
        Set<DocumentType> uploaded = documents.stream()
                .filter(Objects::nonNull)
                .filter(document -> document.getDocumentType() != null)
                .filter(document -> document.getDocumentUrl() != null && !document.getDocumentUrl().isBlank())
                .map(DocumentRequest::getDocumentType)
                .collect(Collectors.toSet());

        boolean allUploadsValid = documents.stream().allMatch(document -> document != null
                && document.getDocumentType() != null
                && document.getDocumentUrl() != null
                && !document.getDocumentUrl().isBlank());
        if (!allUploadsValid
                || requestedTypes.size() != requested.size()
                || documents.size() != uploaded.size()
                || !uploaded.equals(requested)) {
            throw new IllegalArgumentException("Upload exactly the document types requested for correction.");
        }
    }
}
