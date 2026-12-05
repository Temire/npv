package org.pario.npv.api.response;

import lombok.Builder;
import lombok.Value;
import org.pario.npv.model.Document;
import org.pario.npv.model.PropertyAsset;

import java.util.List;

/*
 * Created by Temire - 15/05/2024 (00:06)
 */
@Value
@Builder
public class PropertyAssetResponse {
    PropertyAsset propertyAsset;
    List<DocumentResponse> documents;
}
