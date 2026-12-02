package com.cibermax.ecommerce.modules.usuario.repository;

import com.cibermax.ecommerce.modules.usuario.entity.Usuario;
import com.cibermax.ecommerce.modules.usuario.enums.Rol;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    Optional<Usuario> findByGoogleId(String googleId);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByGoogleId(String googleId);

    long countByRolesContainingAndActiveTrue(Rol rol);
}
