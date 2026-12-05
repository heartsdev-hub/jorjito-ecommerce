package com.cibermax.ecommerce.modules.marca.service;

import com.cibermax.ecommerce.modules.marca.dto.request.MarcaCreateRequest;
import com.cibermax.ecommerce.modules.marca.dto.response.MarcaResponse;
import com.cibermax.ecommerce.modules.marca.entity.Marca;
import com.cibermax.ecommerce.modules.marca.mapper.MarcaMapper;
import com.cibermax.ecommerce.modules.marca.repository.MarcaRepository;
import com.cibermax.ecommerce.shared.exception.DuplicateResourceException;
import com.cibermax.ecommerce.shared.response.ApiResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MarcaService {

    private final MarcaRepository marcaRepository;
    private final MarcaMapper marcaMapper;

    public MarcaService(MarcaRepository marcaRepository, MarcaMapper marcaMapper) {
        this.marcaRepository = marcaRepository;
        this.marcaMapper = marcaMapper;
    }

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
}
