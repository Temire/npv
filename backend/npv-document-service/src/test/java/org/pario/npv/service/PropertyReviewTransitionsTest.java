package org.pario.npv.service;

import org.junit.jupiter.api.Test;
import org.pario.npv.api.request.ApprovalRequest;
import org.pario.npv.api.request.DocumentRequest;
import org.pario.npv.model.enums.ApprovalStatus;
import org.pario.npv.model.enums.DocumentType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PropertyReviewTransitionsTest {
    @Test
    void allowsApproveFromPendingAndResubmitted() {
        var approval = new ApprovalRequest(ApprovalStatus.APPROVED, 1L, null, null);

        assertDoesNotThrow(() -> PropertyReviewTransitions.validateReview(ApprovalStatus.PENDING, approval));
        assertDoesNotThrow(() -> PropertyReviewTransitions.validateReview(ApprovalStatus.RESUBMITTED, approval));
    }

    @Test
    void requiresReasonAndDocumentTypesForCorrectionRequest() {
        assertThrows(IllegalArgumentException.class, () -> PropertyReviewTransitions.validateReview(
                ApprovalStatus.PENDING,
                new ApprovalRequest(ApprovalStatus.RESUBMISSION_REQUESTED, 1L, List.of(), "Blurry scan")));
        assertThrows(IllegalArgumentException.class, () -> PropertyReviewTransitions.validateReview(
                ApprovalStatus.PENDING,
                new ApprovalRequest(ApprovalStatus.RESUBMISSION_REQUESTED, 1L,
                        List.of(DocumentType.SURVEY_PLAN), " ")));
    }

    @Test
    void rejectsReviewOfFinalOrAlreadyReturnedStates() {
        var rejection = new ApprovalRequest(ApprovalStatus.REJECTED, 1L, null, "Incomplete");

        assertThrows(IllegalArgumentException.class,
                () -> PropertyReviewTransitions.validateReview(ApprovalStatus.APPROVED, rejection));
        assertThrows(IllegalArgumentException.class,
                () -> PropertyReviewTransitions.validateReview(ApprovalStatus.REJECTED, rejection));
        assertThrows(IllegalArgumentException.class,
                () -> PropertyReviewTransitions.validateReview(ApprovalStatus.RESUBMISSION_REQUESTED, rejection));
    }

    @Test
    void onlyResubmitsRequestedDocumentTypesWithFiles() {
        var requested = List.of(DocumentType.SURVEY_PLAN);
        var validUpload = List.of(document(DocumentType.SURVEY_PLAN, "/survey.pdf"));

        assertDoesNotThrow(() -> PropertyReviewTransitions.validateResubmission(
                ApprovalStatus.RESUBMISSION_REQUESTED, requested, validUpload));
        assertThrows(IllegalArgumentException.class, () -> PropertyReviewTransitions.validateResubmission(
                ApprovalStatus.PENDING, requested, validUpload));
        assertThrows(IllegalArgumentException.class, () -> PropertyReviewTransitions.validateResubmission(
                ApprovalStatus.RESUBMISSION_REQUESTED, requested,
                List.of(document(DocumentType.PURCHASE_RECEIPT, "/receipt.pdf"))));
        assertThrows(IllegalArgumentException.class, () -> PropertyReviewTransitions.validateResubmission(
                ApprovalStatus.RESUBMISSION_REQUESTED, requested,
                List.of(document(DocumentType.SURVEY_PLAN, " "))));
    }

    private static DocumentRequest document(DocumentType type, String url) {
        return new DocumentRequest(0, type, url, List.of(), 0, 0, 0);
    }
}
