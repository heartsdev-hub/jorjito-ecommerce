package com.cibermax.ecommerce.modules.marca.repository;

import com.cibermax.ecommerce.modules.marca.entity.Marca;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MarcaRepository extends JpaRepository<Marca, UUID> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, UUID id);

    List<Marca> findAllByOrderByNombreAsc();
}
