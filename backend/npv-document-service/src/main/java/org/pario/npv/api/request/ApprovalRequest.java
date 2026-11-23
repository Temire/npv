package org.pario.npv.api.request;

import lombok.Value;
import org.pario.npv.model.enums.ApprovalStatus;
import org.pario.npv.model.enums.DocumentType;

import java.util.List;

/*
 * Created by Temire - 14/06/2024 (16:03)
 */
@Value
public class ApprovalRequest {
    ApprovalStatus status;
    long propertyId;
    List<DocumentType> propertyDocuments;
    String rejectionReason;
}
