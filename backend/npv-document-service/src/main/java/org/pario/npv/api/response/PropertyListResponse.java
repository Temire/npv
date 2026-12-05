package org.pario.npv.api.response;

import org.pario.npv.model.Document;
import org.pario.npv.model.PropertyAsset;
import org.pario.npv.model.enums.ApprovalStatus;
import org.pario.npv.model.enums.DocumentType;
import java.util.List;

/** Reviewer list fields; full records remain available through detail endpoints. */
public record PropertyListResponse(PropertySummary propertyAsset, List<DocumentSummary> documents) {
    public record PropertySummary(long id, String title, String uploaderName, ApprovalStatus approvalStatus) {}
    public record DocumentSummary(DocumentIdentity document) {}
    public record DocumentIdentity(long id, DocumentType documentType) {}

    public static PropertyListResponse of(PropertyAsset asset, List<Document> documents) {
        return new PropertyListResponse(new PropertySummary(asset.getId(), asset.getTitle(),
                asset.getUploaderName(), asset.getApprovalStatus()), documents.stream()
                .map(doc -> new DocumentSummary(new DocumentIdentity(doc.getId(), doc.getDocumentType()))).toList());
    }
}
