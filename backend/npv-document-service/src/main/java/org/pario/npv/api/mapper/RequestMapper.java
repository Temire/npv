package org.pario.npv.api.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import org.pario.npv.api.request.DocumentRequest;
import org.pario.npv.api.request.PropertyRequest;
import org.pario.npv.model.Document;
import org.pario.npv.model.PropertyAsset;

/*
 * Created by Temire - 14/05/2024 (16:11)
 */
@Mapper
public interface RequestMapper {
    RequestMapper INSTANCE = Mappers.getMapper(RequestMapper.class);

    PropertyAsset toPropertyAsset(PropertyRequest request);

    Document toDocument(DocumentRequest request);
}
