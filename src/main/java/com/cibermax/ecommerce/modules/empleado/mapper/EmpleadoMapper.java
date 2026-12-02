package com.cibermax.ecommerce.modules.empleado.mapper;

import com.cibermax.ecommerce.modules.empleado.dto.request.EmpleadoCreateRequest;
import com.cibermax.ecommerce.modules.empleado.dto.request.EmpleadoUpdateRequest;
import com.cibermax.ecommerce.modules.empleado.dto.response.EmpleadoResponse;
import com.cibermax.ecommerce.modules.empleado.entity.Empleado;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface EmpleadoMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "usuario", ignore = true)
    @Mapping(target = "fotoPerfil", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Empleado toEntity(EmpleadoCreateRequest request);

    @Mapping(target = "usuarioId", source = "usuario.id")
    @Mapping(target = "email", source = "usuario.email")
    @Mapping(target = "roles", source = "usuario.roles")
    EmpleadoResponse toResponse(Empleado entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "usuario", ignore = true)
    @Mapping(target = "fotoPerfil", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntity(EmpleadoUpdateRequest request, @MappingTarget Empleado entity);
}
