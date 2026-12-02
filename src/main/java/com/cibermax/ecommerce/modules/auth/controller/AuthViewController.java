package com.cibermax.ecommerce.modules.auth.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthViewController {

    @GetMapping({"/", "/login", "/admin/login"})
    public String login() {
        return "auth/login";
    }

    @GetMapping({"/admin", "/admin/menu"})
    public String adminMenu(Model model) {
        model.addAttribute("usuarioNombre", "Admin CiberMax");
        model.addAttribute("usuarioRol", "Administrador");
        model.addAttribute("usuarioFoto", null);
        return "admin/menu";
    }
}
