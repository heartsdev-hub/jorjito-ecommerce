package com.cibermax.ecommerce.modules.marca.mapper;

import com.cibermax.ecommerce.modules.marca.dto.request.MarcaCreateRequest;
import com.cibermax.ecommerce.modules.marca.dto.response.MarcaResponse;
import com.cibermax.ecommerce.modules.marca.entity.Marca;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MarcaMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Marca toEntity(MarcaCreateRequest request);

    MarcaResponse toResponse(Marca entity);
}
