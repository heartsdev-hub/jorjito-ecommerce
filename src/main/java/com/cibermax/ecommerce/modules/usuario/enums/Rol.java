package com.cibermax.ecommerce.modules.usuario.enums;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public enum Rol {
    CLIENTE(Set.of()),
    ADMINISTRADOR(EnumSet.allOf(Permiso.class)),
    VENDEDOR(Set.of()),
    ALMACENERO(Set.of());

    private final Set<Permiso> permisos;

    Rol(Set<Permiso> permisos) {
        this.permisos = permisos.isEmpty()
                ? Set.of()
                : Collections.unmodifiableSet(EnumSet.copyOf(permisos));
    }

    public Set<Permiso> getPermisos() {
        return permisos;
    }
}
