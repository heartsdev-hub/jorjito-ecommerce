package com.cibermax.ecommerce.modules.marca.service;

import com.cibermax.ecommerce.modules.marca.dto.request.MarcaCreateRequest;
import com.cibermax.ecommerce.modules.marca.dto.request.MarcaUpdateRequest;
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
import java.util.List;
import java.util.Optional;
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

    @Test
    @DisplayName("findAll retorna las marcas ordenadas por el repositorio")
    void findAll_returnsBrands() {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        Marca first = new Marca(firstId, "Kingston", null, null);
        Marca second = new Marca(secondId, "Logitech", null, null);
        MarcaResponse firstResponse = new MarcaResponse(firstId, "Kingston", null, null);
        MarcaResponse secondResponse = new MarcaResponse(secondId, "Logitech", null, null);

        when(marcaRepository.findAllByOrderByNombreAsc()).thenReturn(List.of(first, second));
        when(marcaMapper.toResponse(first)).thenReturn(firstResponse);
        when(marcaMapper.toResponse(second)).thenReturn(secondResponse);

        ApiResult<List<MarcaResponse>> result = marcaService.findAll();

        assertThat(result.success()).isTrue();
        assertThat(result.message()).isEqualTo("Marcas obtenidas correctamente");
        assertThat(result.data()).containsExactly(firstResponse, secondResponse);
        verify(marcaRepository).findAllByOrderByNombreAsc();
    }

    @Test
    @DisplayName("update modifica una marca y recorta espacios externos")
    void update_savesBrand() {
        UUID id = UUID.randomUUID();
        Instant timestamp = Instant.parse("2026-01-01T10:00:00Z");
        Marca entity = new Marca(id, "Logitech", timestamp, timestamp);
        Marca saved = new Marca(id, "Logitech G", timestamp, timestamp.plusSeconds(60));
        MarcaResponse response = new MarcaResponse(id, "Logitech G", timestamp, timestamp.plusSeconds(60));

        when(marcaRepository.findById(id)).thenReturn(Optional.of(entity));
        when(marcaRepository.existsByNombreIgnoreCaseAndIdNot("Logitech G", id)).thenReturn(false);
        when(marcaRepository.saveAndFlush(entity)).thenReturn(saved);
        when(marcaMapper.toResponse(saved)).thenReturn(response);

        ApiResult<MarcaResponse> result = marcaService.update(id, new MarcaUpdateRequest("  Logitech G  "));

        assertThat(result.success()).isTrue();
        assertThat(result.message()).isEqualTo("Marca actualizada correctamente");
        assertThat(result.data()).isEqualTo(response);
        verify(marcaMapper).updateEntity(new MarcaUpdateRequest("Logitech G"), entity);
        verify(marcaRepository).saveAndFlush(entity);
    }

    @Test
    @DisplayName("update rechaza un nombre duplicado sin persistir")
    void update_rejectsDuplicateName() {
        UUID id = UUID.randomUUID();
        Marca entity = new Marca(id, "Logitech", null, null);
        when(marcaRepository.findById(id)).thenReturn(Optional.of(entity));
        when(marcaRepository.existsByNombreIgnoreCaseAndIdNot("Kingston", id)).thenReturn(true);

        assertThatThrownBy(() -> marcaService.update(id, new MarcaUpdateRequest("Kingston")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Ya existe otra marca con el nombre indicado");

        verify(marcaRepository, never()).saveAndFlush(any(Marca.class));
        verify(marcaMapper, never()).updateEntity(any(MarcaUpdateRequest.class), any(Marca.class));
    }
}
