package org.pario.npv.api.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/*
 * Created by Temire - 14/05/2024 (16:11)
 */
@Mapper
public interface RequestMapper {
    RequestMapper INSTANCE = Mappers.getMapper(RequestMapper.class);

}
