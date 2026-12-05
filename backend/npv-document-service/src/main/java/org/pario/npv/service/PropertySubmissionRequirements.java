package org.pario.npv.service;

import org.pario.npv.api.request.DocumentRequest;
import org.pario.npv.api.request.PropertyRequest;
import org.pario.npv.model.enums.DocumentType;

import java.util.List;
import java.util.Objects;

/** Validates the minimum document set agreed for a client property submission. */
public final class PropertySubmissionRequirements {
    private PropertySubmissionRequirements() {}

    public static void validateProperty(PropertyRequest request) {
        if (request == null
                || request.getUserId() <= 0
                || isBlank(request.getBuyerFirstName())
                || isBlank(request.getBuyerLastName())
                || isBlank(request.getBuyerAddress())
                || isBlank(request.getSellerFirstName())
                || isBlank(request.getSellerLastName())
                || isBlank(request.getSellerAddress())
                || isBlank(request.getUploaderName())
                || isBlank(request.getUploaderAddress())
                || isBlank(request.getUploaderEmail())
                || isBlank(request.getUploaderPhone())) {
            throw new IllegalArgumentException(
                    "A submitter profile, submitter name, address, email, phone number, and complete buyer and seller details are required.");
        }
    }

    public static void validateDocuments(List<DocumentRequest> documents) {
        if (documents == null || documents.isEmpty()) {
            throw new IllegalArgumentException("A survey plan and financial record are required.");
        }

        boolean hasSurveyPlan = documents.stream()
                .filter(Objects::nonNull)
                .anyMatch(document -> document.getDocumentType() == DocumentType.SURVEY_PLAN
                        && hasFile(document));
        boolean hasFinancialRecord = documents.stream()
                .filter(Objects::nonNull)
                .anyMatch(document -> isFinancialRecord(document.getDocumentType()) && hasFile(document));

        if (!hasSurveyPlan || !hasFinancialRecord) {
            throw new IllegalArgumentException(
                    "A survey plan and at least one purchase receipt, deed of assignment, or contract of sale are required.");
        }
    }

    public static void validateAgentAffidavit(String uploadedBy, List<DocumentRequest> documents) {
        if ("Agent".equalsIgnoreCase(uploadedBy)
                && (documents == null || documents.stream().filter(Objects::nonNull)
                .noneMatch(document -> document.getDocumentType() == DocumentType.AGENT_AFFIDAVIT
                        && hasFile(document)))) {
            throw new IllegalArgumentException("An agent affidavit is required when the property is submitted by an agent.");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static boolean hasFile(DocumentRequest document) {
        return document.getDocumentUrl() != null && !document.getDocumentUrl().isBlank();
    }

    private static boolean isFinancialRecord(DocumentType type) {
        return type == DocumentType.PURCHASE_RECEIPT
                || type == DocumentType.DEED_OF_ASSIGNMENT
                || type == DocumentType.CONTRACT_OF_SALE;
    }
}
