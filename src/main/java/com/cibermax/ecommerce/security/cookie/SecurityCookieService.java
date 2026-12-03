package com.cibermax.ecommerce.security.cookie;

import com.cibermax.ecommerce.security.config.JwtProperties;
import com.cibermax.ecommerce.security.config.SecurityCookieProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class SecurityCookieService {

    private final SecurityCookieProperties cookieProperties;
    private final JwtProperties jwtProperties;

    public SecurityCookieService(
            SecurityCookieProperties cookieProperties,
            JwtProperties jwtProperties
    ) {
        this.cookieProperties = cookieProperties;
        this.jwtProperties = jwtProperties;
    }

    public void writeTokens(
            HttpServletResponse response,
            String accessToken,
            String refreshToken
    ) {
        response.addHeader("Set-Cookie", accessCookie(accessToken).toString());
        response.addHeader("Set-Cookie", refreshCookie(refreshToken).toString());
    }

    public void clearTokens(HttpServletResponse response) {
        response.addHeader("Set-Cookie", expiredCookie(cookieProperties.accessTokenName(), "/", cookieProperties.sameSite()).toString());
        response.addHeader("Set-Cookie", expiredCookie(cookieProperties.refreshTokenName(), cookieProperties.refreshPath(), cookieProperties.refreshSameSite()).toString());
    }

    public String refreshToken(HttpServletRequest request) {
        return cookie(request, cookieProperties.refreshTokenName());
    }

    private ResponseCookie accessCookie(String value) {
        return ResponseCookie.from(cookieProperties.accessTokenName(), value)
                .httpOnly(true)
                .secure(cookieProperties.secure())
                .sameSite(cookieProperties.sameSite())
                .path("/")
                .maxAge(jwtProperties.accessTokenTtl())
                .build();
    }

    private ResponseCookie refreshCookie(String value) {
        return ResponseCookie.from(cookieProperties.refreshTokenName(), value)
                .httpOnly(true)
                .secure(cookieProperties.secure())
                .sameSite(cookieProperties.refreshSameSite())
                .path(cookieProperties.refreshPath())
                .maxAge(jwtProperties.refreshTokenTtl())
                .build();
    }

    private ResponseCookie expiredCookie(String name, String path, String sameSite) {
        return ResponseCookie.from(name, "")
                .httpOnly(true)
                .secure(cookieProperties.secure())
                .sameSite(sameSite)
                .path(path)
                .maxAge(Duration.ZERO)
                .build();
    }

    private String cookie(HttpServletRequest request, String name) {
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
