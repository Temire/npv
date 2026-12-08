package org.pario.npv.api.response;

import org.pario.npv.model.PropertyAsset;
import org.pario.npv.model.enums.ApprovalStatus;

/** Mutation receipt. Read endpoints retain the complete property and documents. */
public record PropertySubmissionResponse(long propertyId, ApprovalStatus approvalStatus) {
    public static PropertySubmissionResponse of(PropertyAsset asset) {
        return new PropertySubmissionResponse(asset.getId(), asset.getApprovalStatus());
    }
}
