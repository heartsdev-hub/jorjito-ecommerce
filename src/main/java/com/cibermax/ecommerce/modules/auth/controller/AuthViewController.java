package com.cibermax.ecommerce.modules.auth.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthViewController {

    @GetMapping({"/", "/login", "/admin/login"})
    public String login() {
        return "auth/login";
    }
}
