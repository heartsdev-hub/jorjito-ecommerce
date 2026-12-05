package com.cibermax.ecommerce.modules.marca.mapper;

import com.cibermax.ecommerce.modules.marca.dto.request.MarcaCreateRequest;
import com.cibermax.ecommerce.modules.marca.dto.response.MarcaResponse;
import com.cibermax.ecommerce.modules.marca.entity.Marca;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MarcaMapperTest {

    private final MarcaMapper mapper = Mappers.getMapper(MarcaMapper.class);

    @Test
    void toEntity_mapsNameAndLeavesAuditFieldsForPersistence() {
        Marca result = mapper.toEntity(new MarcaCreateRequest("Logitech"));

        assertThat(result.getNombre()).isEqualTo("Logitech");
        assertThat(result.getId()).isNull();
        assertThat(result.getCreatedAt()).isNull();
        assertThat(result.getUpdatedAt()).isNull();
    }

    @Test
    void toResponse_mapsPersistedBrand() {
        UUID id = UUID.randomUUID();
        Instant timestamp = Instant.parse("2026-01-01T10:00:00Z");
        Marca entity = new Marca(id, "Logitech", timestamp, timestamp);

        MarcaResponse result = mapper.toResponse(entity);

        assertThat(result.id()).isEqualTo(id);
        assertThat(result.nombre()).isEqualTo("Logitech");
        assertThat(result.createdAt()).isEqualTo(timestamp);
        assertThat(result.updatedAt()).isEqualTo(timestamp);
    }
}
