package com.cibermax.ecommerce.modules.auth.controller;

import com.cibermax.ecommerce.modules.auth.dto.AuthSessionResponse;
import com.cibermax.ecommerce.modules.auth.dto.AuthUserResponse;
import com.cibermax.ecommerce.modules.auth.dto.LoginRequest;
import com.cibermax.ecommerce.modules.auth.dto.PasswordChangeRequest;
import com.cibermax.ecommerce.modules.auth.service.AuthService;
import com.cibermax.ecommerce.security.cookie.SecurityCookieService;
import com.cibermax.ecommerce.shared.response.ApiResult;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.security.core.Authentication;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.UUID;

@Controller
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;
    private final SecurityCookieService cookieService;

    public AuthController(AuthService authService, SecurityCookieService cookieService) {
        this.authService = authService;
        this.cookieService = cookieService;
    }

    @PostMapping("/login")
    public String login(
            @Valid @ModelAttribute LoginRequest request,
            BindingResult bindingResult,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        if (bindingResult.hasErrors()) {
            return "redirect:/login?error=true";
        }
        try {
            AuthService.LoginOutcome outcome = authService.login(
                    request, ip(httpRequest), httpRequest.getHeader("User-Agent"), correlationId(httpRequest)
            );
            cookieService.writeTokens(httpResponse, outcome.accessToken(), outcome.refreshToken());
            return "redirect:/admin/menu";
        } catch (RuntimeException exception) {
            return "redirect:/login?error=true";
        }
    }

    @PostMapping("/auth/refresh")
    @ResponseBody
    public ResponseEntity<ApiResult<AuthUserResponse>> refresh(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        AuthService.LoginOutcome outcome = authService.refresh(
                cookieService.refreshToken(request), ip(request), request.getHeader("User-Agent"), correlationId(request)
        );
        cookieService.writeTokens(response, outcome.accessToken(), outcome.refreshToken());
        return ResponseEntity.ok(ApiResult.success("Token renovado correctamente", outcome.user()));
    }

    @PostMapping("/auth/logout")
    public String logout(
            Authentication authentication,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        revokeSessionSafely(authentication, request);
        cookieService.clearTokens(response);
        preventProtectedPageCaching(response);
        return "redirect:/admin/login?logout=true";
    }

    @GetMapping("/auth/logout")
    public String logoutFromBrowser(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        revokeSessionSafely(null, request);
        cookieService.clearTokens(response);
        preventProtectedPageCaching(response);
        return "redirect:/admin/login?logout=true";
    }

    private void revokeSessionSafely(Authentication authentication, HttpServletRequest request) {
        try {
            authService.logout(
                    authentication,
                    cookieService.refreshToken(request),
                    ip(request),
                    request.getHeader("User-Agent"),
                    correlationId(request)
            );
        } catch (RuntimeException exception) {
            log.warn("No se pudo revocar la sesión durante el cierre; se limpiarán las cookies", exception);
        }
    }

    @PostMapping("/auth/logout-all")
    @ResponseBody
    public ResponseEntity<ApiResult<Void>> logoutAll(
            Authentication authentication,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        authService.logoutAll(authentication, ip(request), request.getHeader("User-Agent"), correlationId(request));
        cookieService.clearTokens(response);
        return ResponseEntity.ok(ApiResult.success("Sesiones cerradas correctamente", null));
    }

    @GetMapping("/auth/me")
    @ResponseBody
    public ResponseEntity<ApiResult<AuthUserResponse>> me(Authentication authentication) {
        return ResponseEntity.ok(ApiResult.success("Usuario autenticado", authService.currentUser(authentication)));
    }

    @GetMapping("/auth/sessions")
    @ResponseBody
    public ResponseEntity<ApiResult<List<AuthSessionResponse>>> sessions(Authentication authentication) {
        return ResponseEntity.ok(ApiResult.success("Sesiones activas", authService.sessions(authentication)));
    }

    @PostMapping("/auth/sessions/{id}/revoke")
    @ResponseBody
    public ResponseEntity<ApiResult<Void>> revokeSession(
            @PathVariable UUID id,
            Authentication authentication,
            HttpServletRequest request
    ) {
        authService.revokeSession(authentication, id, ip(request), request.getHeader("User-Agent"), correlationId(request));
        return ResponseEntity.ok(ApiResult.success("Sesión revocada correctamente", null));
    }

    @GetMapping("/auth/change-password")
    public String changePasswordView() {
        return "auth/change-password";
    }

    @PostMapping("/auth/change-password")
    public String changePassword(
            @Valid @ModelAttribute PasswordChangeRequest request,
            BindingResult bindingResult,
            Authentication authentication,
            HttpServletRequest httpRequest,
            HttpServletResponse response
    ) {
        if (bindingResult.hasErrors()) {
            return "auth/change-password";
        }
        authService.changePassword(authentication, request, ip(httpRequest), httpRequest.getHeader("User-Agent"), correlationId(httpRequest));
        cookieService.clearTokens(response);
        preventProtectedPageCaching(response);
        return "redirect:/admin/login?logout=true";
    }

    private void preventProtectedPageCaching(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Expires", "0");
    }

    private String ip(HttpServletRequest request) {
        return request.getRemoteAddr();
    }

    private String correlationId(HttpServletRequest request) {
        String correlationId = request.getHeader("X-Correlation-Id");
        return correlationId == null || correlationId.isBlank() ? UUID.randomUUID().toString() : correlationId;
    }
}
