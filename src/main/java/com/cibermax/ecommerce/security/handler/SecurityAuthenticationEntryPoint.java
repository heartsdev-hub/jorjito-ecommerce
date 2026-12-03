package com.cibermax.ecommerce.security.handler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class SecurityAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {
        if (request.getRequestURI().startsWith("/api/") || request.getRequestURI().startsWith("/auth/")) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Autenticación requerida");
            return;
        }
        response.sendRedirect("/admin/login?error=unauthorized");
    }
}
