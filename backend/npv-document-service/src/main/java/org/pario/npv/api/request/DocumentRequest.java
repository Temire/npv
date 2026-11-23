package org.pario.npv.api.request;

import lombok.Value;
import org.pario.npv.model.SideData;
import org.pario.npv.model.enums.DocumentType;

import java.util.List;

/*
 * Created by Temire - 14/05/2024 (16:13)
 */
@Value
public class DocumentRequest {
    long propertyAssetId;
    DocumentType documentType;
    String documentUrl; // Path to uploaded document file or URL
    List<SideData> sideData;
    double northing, easting;
    int zone;
}
