package com.starter.core.modules.auth.controller;

import com.starter.core.config.SecurityProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class AuthCookieHelper {

    private final SecurityProperties securityProperties;

    public void writeRefreshCookie(HttpServletResponse response, String rawRefreshToken) {
        SecurityProperties.Cookie cfg = securityProperties.getCookie();
        ResponseCookie.ResponseCookieBuilder builder =
                ResponseCookie.from(cfg.getRefreshCookieName(), rawRefreshToken)
                        .httpOnly(cfg.isHttpOnly())
                        .secure(cfg.isSecure())
                        .path(cfg.getRefreshCookiePath())
                        .sameSite(cfg.getSameSite())
                        .maxAge(securityProperties.getJwt().getRefreshExpirationSeconds());

        if (StringUtils.hasText(cfg.getDomain())) {
            builder.domain(cfg.getDomain());
        }
        response.addHeader(HttpHeaders.SET_COOKIE, builder.build().toString());
    }

    public void clearRefreshCookie(HttpServletResponse response) {
        SecurityProperties.Cookie cfg = securityProperties.getCookie();
        ResponseCookie.ResponseCookieBuilder builder =
                ResponseCookie.from(cfg.getRefreshCookieName(), "")
                        .httpOnly(cfg.isHttpOnly())
                        .secure(cfg.isSecure())
                        .path(cfg.getRefreshCookiePath())
                        .sameSite(cfg.getSameSite())
                        .maxAge(0);

        if (StringUtils.hasText(cfg.getDomain())) {
            builder.domain(cfg.getDomain());
        }
        response.addHeader(HttpHeaders.SET_COOKIE, builder.build().toString());
    }

    public String readRefreshCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        String cookieName = securityProperties.getCookie().getRefreshCookieName();
        for (Cookie cookie : cookies) {
            if (cookieName.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
