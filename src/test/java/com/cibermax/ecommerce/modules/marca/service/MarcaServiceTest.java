package com.cibermax.ecommerce.modules.marca.service;

import com.cibermax.ecommerce.modules.marca.dto.request.MarcaCreateRequest;
import com.cibermax.ecommerce.modules.marca.dto.response.MarcaResponse;
import com.cibermax.ecommerce.modules.marca.entity.Marca;
import com.cibermax.ecommerce.modules.marca.mapper.MarcaMapper;
import com.cibermax.ecommerce.modules.marca.repository.MarcaRepository;
import com.cibermax.ecommerce.shared.exception.DuplicateResourceException;
import com.cibermax.ecommerce.shared.response.ApiResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MarcaServiceTest {

    @Mock
    private MarcaRepository marcaRepository;

    @Mock
    private MarcaMapper marcaMapper;

    @InjectMocks
    private MarcaService marcaService;

    @Test
    @DisplayName("create registra una marca y recorta espacios externos")
    void create_savesBrand() {
        MarcaCreateRequest request = new MarcaCreateRequest("  Logitech  ");
        UUID id = UUID.randomUUID();
        Instant timestamp = Instant.parse("2026-01-01T10:00:00Z");
        Marca entity = new Marca(null, "Logitech", null, null);
        Marca saved = new Marca(id, "Logitech", timestamp, timestamp);
        MarcaResponse response = new MarcaResponse(id, "Logitech", timestamp, timestamp);

        when(marcaRepository.existsByNombreIgnoreCase("Logitech")).thenReturn(false);
        when(marcaMapper.toEntity(new MarcaCreateRequest("Logitech"))).thenReturn(entity);
        when(marcaRepository.saveAndFlush(entity)).thenReturn(saved);
        when(marcaMapper.toResponse(saved)).thenReturn(response);

        ApiResult<MarcaResponse> result = marcaService.create(request);

        assertThat(result.success()).isTrue();
        assertThat(result.message()).isEqualTo("Marca creada correctamente");
        assertThat(result.data()).isEqualTo(response);
        verify(marcaRepository).saveAndFlush(entity);
    }

    @Test
    @DisplayName("create rechaza una marca duplicada sin persistir")
    void create_rejectsDuplicateName() {
        MarcaCreateRequest request = new MarcaCreateRequest("Logitech");
        when(marcaRepository.existsByNombreIgnoreCase("Logitech")).thenReturn(true);

        assertThatThrownBy(() -> marcaService.create(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Ya existe una marca con el nombre indicado");

        verify(marcaRepository, never()).saveAndFlush(any(Marca.class));
        verify(marcaMapper, never()).toEntity(any(MarcaCreateRequest.class));
    }
}
