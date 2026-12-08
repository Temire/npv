package org.pario.npv.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.pario.npv.api.response.PropertySubmissionResponse;
import org.pario.npv.model.PropertyAsset;
import org.pario.npv.model.enums.ApprovalStatus;
import static org.junit.jupiter.api.Assertions.*;

class PropertySubmissionPayloadTest {
    @Test void receiptContainsOnlyPersistedIdentityAndReviewStatus() throws Exception {
        var mapper = new ObjectMapper();
        for (var status : new ApprovalStatus[]{ApprovalStatus.PENDING, ApprovalStatus.RESUBMITTED}) {
            var asset = new PropertyAsset();
            asset.setId(12L);
            asset.setApprovalStatus(status);
            asset.setBuyerAddress("Private address");
            asset.setConsentLetterUrl("private-file");
            var bytes = mapper.writeValueAsBytes(PropertySubmissionResponse.of(asset));
            var json = mapper.readTree(bytes);
            assertEquals(2, json.size());
            assertEquals(12, json.get("propertyId").asLong());
            assertEquals(status.name(), json.get("approvalStatus").asText());
            assertTrue(bytes.length < 64);
        }
    }
    @Test void reviewerListKeepsLabelsWithoutDocumentsOrCoordinates() throws Exception {
        var mapper = new ObjectMapper();
        var asset = new PropertyAsset(); asset.setId(12L); asset.setTitle("Test property");
        asset.setUploaderName("Test owner"); asset.setApprovalStatus(ApprovalStatus.PENDING);
        asset.setBuyerAddress("Private address");
        var document = new org.pario.npv.model.Document(); document.setId(8L);
        document.setDocumentType(org.pario.npv.model.enums.DocumentType.SURVEY_PLAN);
        document.setDocumentUrl("private-file");
        var json = mapper.valueToTree(org.pario.npv.api.response.PropertyListResponse.of(asset, java.util.List.of(document)));
        assertEquals("Test property", json.at("/propertyAsset/title").asText());
        assertEquals("SURVEY_PLAN", json.at("/documents/0/document/documentType").asText());
        assertEquals(4, json.get("propertyAsset").size());
        assertEquals(2, json.at("/documents/0/document").size());
        assertFalse(json.toString().contains("private-file"));
        assertFalse(json.toString().contains("Private address"));
        var beforeResponse = org.pario.npv.api.response.PropertyAssetResponse.builder().propertyAsset(asset)
                .documents(java.util.List.of(org.pario.npv.api.response.DocumentResponse.builder().document(document).build())).build();
        int before = mapper.writeValueAsBytes(beforeResponse).length;
        int after = mapper.writeValueAsBytes(json).length;
        int receipt = mapper.writeValueAsBytes(PropertySubmissionResponse.of(asset)).length;
        assertTrue(after < before);
        System.out.printf("Synthetic property JSON bytes: detail %d, list %d, receipt %d%n", before, after, receipt);
    }}
