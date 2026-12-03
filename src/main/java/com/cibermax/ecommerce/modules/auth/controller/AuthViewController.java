package com.cibermax.ecommerce.modules.auth.controller;

import com.cibermax.ecommerce.modules.empleado.repository.EmpleadoRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.UUID;

@Controller
public class AuthViewController {

    private final EmpleadoRepository empleadoRepository;

    public AuthViewController(EmpleadoRepository empleadoRepository) {
        this.empleadoRepository = empleadoRepository;
    }

    @GetMapping({"/", "/login", "/admin/login"})
    public String login() {
        return "auth/login";
    }

    @GetMapping({"/admin", "/admin/menu"})
    public String adminMenu(Model model, Authentication authentication) {
        String name = "Jack Pérez";
        String role = "Administrador";
        String photo = null;
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            try {
                UUID userId = UUID.fromString(jwt.getSubject());
                empleadoRepository.findByUsuarioId(userId).ifPresent(employee -> {
                    model.addAttribute("usuarioNombre", displayName(employee.getNombres(), employee.getApellidos()));
                    model.addAttribute("usuarioRol", employee.getUsuario().getRoles().stream().findFirst().map(Enum::name).orElse("Empleado"));
                    if (employee.getFotoPerfil() != null && !employee.getFotoPerfil().isBlank()) {
                        model.addAttribute("usuarioFoto", "/uploads/profile/" + employee.getFotoPerfil());
                    }
                });
            } catch (IllegalArgumentException ignored) {
                // Se conservan los valores genéricos del panel.
            }
        }
        if (!model.containsAttribute("usuarioNombre")) model.addAttribute("usuarioNombre", name);
        if (!model.containsAttribute("usuarioRol")) model.addAttribute("usuarioRol", role);
        if (!model.containsAttribute("usuarioFoto")) model.addAttribute("usuarioFoto", photo);
        return "admin/menu";
    }

    private String displayName(String nombres, String apellidos) {
        String firstName = firstWord(nombres);
        String firstSurname = firstWord(apellidos);
        String displayName = (firstName + " " + firstSurname).trim();
        return displayName.isBlank() ? "Jack Pérez" : displayName;
    }

    private String firstWord(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.trim().split("\\s+")[0];
    }
}
