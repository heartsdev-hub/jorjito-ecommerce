package com.cibermax.ecommerce.modules.marca.service;

import com.cibermax.ecommerce.modules.marca.dto.request.MarcaCreateRequest;
import com.cibermax.ecommerce.modules.marca.dto.request.MarcaUpdateRequest;
import com.cibermax.ecommerce.modules.marca.dto.response.MarcaResponse;
import com.cibermax.ecommerce.modules.marca.entity.Marca;
import com.cibermax.ecommerce.modules.marca.mapper.MarcaMapper;
import com.cibermax.ecommerce.modules.marca.repository.MarcaRepository;
import com.cibermax.ecommerce.shared.exception.DuplicateResourceException;
import com.cibermax.ecommerce.shared.exception.ResourceNotFoundException;
import com.cibermax.ecommerce.shared.response.ApiResult;
import org.springframework.stereotype.Service;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class MarcaService {

    private final MarcaRepository marcaRepository;
    private final MarcaMapper marcaMapper;

    public MarcaService(MarcaRepository marcaRepository, MarcaMapper marcaMapper) {
        this.marcaRepository = marcaRepository;
        this.marcaMapper = marcaMapper;
    }

    @CacheEvict(cacheNames = "marcas:list:v1", key = "'all'")
    @Transactional
    public ApiResult<MarcaResponse> create(MarcaCreateRequest request) {
        String nombre = request.nombre().trim();
        if (marcaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new DuplicateResourceException("Ya existe una marca con el nombre indicado");
        }

        Marca marca = marcaMapper.toEntity(new MarcaCreateRequest(nombre));
        Marca saved = marcaRepository.saveAndFlush(marca);

        return ApiResult.success(
                "Marca creada correctamente",
                marcaMapper.toResponse(saved)
        );
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = "marcas:list:v1", key = "'all'")
    })
    @Transactional
    public ApiResult<MarcaResponse> update(UUID id, MarcaUpdateRequest request) {
        Marca marca = marcaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró la marca con id: " + id));

        String nombre = request.nombre().trim();
        if (marcaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new DuplicateResourceException("Ya existe otra marca con el nombre indicado");
        }

        marcaMapper.updateEntity(new MarcaUpdateRequest(nombre), marca);
        Marca updated = marcaRepository.saveAndFlush(marca);

        return ApiResult.success(
                "Marca actualizada correctamente",
                marcaMapper.toResponse(updated)
        );
    }

    @Transactional(readOnly = true)
    public ApiResult<MarcaResponse> findById(UUID id) {
        Marca marca = marcaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró la marca con id: " + id));

        return ApiResult.success("Marca obtenida correctamente", marcaMapper.toResponse(marca));
    }

    @Cacheable(cacheNames = "marcas:list:v1", key = "'all'", sync = true)
    @Transactional(readOnly = true)
    public ApiResult<List<MarcaResponse>> findAll() {
        List<MarcaResponse> marcas = marcaRepository.findAllByOrderByNombreAsc()
                .stream()
                .map(marcaMapper::toResponse)
                .toList();

        return ApiResult.success("Marcas obtenidas correctamente", marcas);
    }
}
