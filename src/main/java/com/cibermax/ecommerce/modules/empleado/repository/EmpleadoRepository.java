package com.cibermax.ecommerce.modules.empleado.repository;

import com.cibermax.ecommerce.modules.empleado.entity.Empleado;
import com.cibermax.ecommerce.modules.empleado.enums.TipoDocumento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EmpleadoRepository extends JpaRepository<Empleado, UUID> {

    boolean existsByTipoDocumentoAndNumeroDocumento(TipoDocumento tipoDocumento, String numeroDocumento);

    boolean existsByTipoDocumentoAndNumeroDocumentoAndIdNot(
            TipoDocumento tipoDocumento,
            String numeroDocumento,
            UUID id
    );

    Optional<Empleado> findByTipoDocumentoAndNumeroDocumento(TipoDocumento tipoDocumento, String numeroDocumento);

    Optional<Empleado> findByUsuarioId(UUID usuarioId);

    Page<Empleado> findByNombresContainingIgnoreCaseOrApellidosContainingIgnoreCase(
            String nombres,
            String apellidos,
            Pageable pageable
    );

    boolean existsByUsuarioId(UUID usuarioId);
}
