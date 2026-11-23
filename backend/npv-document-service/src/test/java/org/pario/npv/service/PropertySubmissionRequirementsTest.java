package org.pario.npv.service;

import org.junit.jupiter.api.Test;
import org.pario.npv.api.request.DocumentRequest;
import org.pario.npv.model.enums.DocumentType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PropertySubmissionRequirementsTest {
    @Test
    void acceptsSurveyPlanAndReceipt() {
        assertDoesNotThrow(() -> PropertySubmissionRequirements.validateDocuments(List.of(
                document(DocumentType.SURVEY_PLAN, "/survey.pdf"),
                document(DocumentType.PURCHASE_RECEIPT, "/receipt.pdf"))));
    }

    @Test
    void rejectsSurveyPlanWithoutFinancialRecord() {
        assertThrows(IllegalArgumentException.class, () ->
                PropertySubmissionRequirements.validateDocuments(List.of(
                        document(DocumentType.SURVEY_PLAN, "/survey.pdf"),
                        document(DocumentType.CERTIFICATE_OF_OCCUPANCY, "/title.pdf"))));
    }

    @Test
    void rejectsFinancialRecordWithoutSurveyPlan() {
        assertThrows(IllegalArgumentException.class, () ->
                PropertySubmissionRequirements.validateDocuments(List.of(
                        document(DocumentType.CONTRACT_OF_SALE, "/contract.pdf"))));
    }

    @Test
    void rejectsMissingDocumentFile() {
        assertThrows(IllegalArgumentException.class, () ->
                PropertySubmissionRequirements.validateDocuments(List.of(
                        document(DocumentType.SURVEY_PLAN, "/survey.pdf"),
                        document(DocumentType.DEED_OF_ASSIGNMENT, " "))));
    }

    @Test
    void requiresAgentAffidavitForAgentSubmitter() {
        List<DocumentRequest> documents = List.of(
                document(DocumentType.SURVEY_PLAN, "/survey.pdf"),
                document(DocumentType.PURCHASE_RECEIPT, "/receipt.pdf"));

        assertThrows(IllegalArgumentException.class,
                () -> PropertySubmissionRequirements.validateAgentAffidavit("Agent", documents));
        assertDoesNotThrow(() -> PropertySubmissionRequirements.validateAgentAffidavit("Buyer", documents));
        assertDoesNotThrow(() -> PropertySubmissionRequirements.validateAgentAffidavit("Agent", List.of(
                document(DocumentType.AGENT_AFFIDAVIT, "/affidavit.pdf"))));
    }

    @Test
    void rejectsAgentAffidavitWithoutUploadedFile() {
        assertThrows(IllegalArgumentException.class,
                () -> PropertySubmissionRequirements.validateAgentAffidavit("Agent", List.of(
                        document(DocumentType.AGENT_AFFIDAVIT, " "))));
    }

    @Test
    void rejectsPropertyWithoutSubmitterProfileOrPartyDetails() {
        assertThrows(IllegalArgumentException.class,
                () -> PropertySubmissionRequirements.validateProperty(null));
    }

    private static DocumentRequest document(DocumentType type, String url) {
        return new DocumentRequest(0, type, url, List.of(), 0, 0, 0);
    }
}
