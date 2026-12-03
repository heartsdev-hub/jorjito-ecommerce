package com.cibermax.ecommerce.security.authentication;

import com.cibermax.ecommerce.modules.empleado.repository.EmpleadoRepository;
import com.cibermax.ecommerce.modules.usuario.entity.Usuario;
import com.cibermax.ecommerce.modules.usuario.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;
    private final EmpleadoRepository empleadoRepository;

    public CustomUserDetailsService(
            UsuarioRepository usuarioRepository,
            EmpleadoRepository empleadoRepository
    ) {
        this.usuarioRepository = usuarioRepository;
        this.empleadoRepository = empleadoRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(username.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Credenciales inválidas"));

        if (!empleadoRepository.findByUsuarioId(usuario.getId())
                .map(empleado -> Boolean.TRUE.equals(empleado.getActive()))
                .orElse(false)) {
            throw new UsernameNotFoundException("Credenciales inválidas");
        }
        return usuario;
    }
}
