package com.example.portal.config;

import com.example.portal.model.AuthUser;
import com.example.portal.service.JwtService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Optional;

/**
 * Requires a valid JWT, sent either as cookie {@code portal_token} (browser pages) or as
 * {@code Authorization: Bearer ...} (API clients). Browsers are redirected to the login page,
 * API calls get 401.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String COOKIE_NAME = "portal_token";
    /** Request attribute holding the {@link AuthUser}. */
    public static final String USER_ATTR = "authUser";

    private final JwtService jwt;

    public AuthInterceptor(JwtService jwt) {
        this.jwt = jwt;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        Optional<AuthUser> user = jwt.parse(tokenFrom(request));
        if (user.isPresent()) {
            request.setAttribute(USER_ATTR, user.get());
            MDC.put("user", user.get().getLoginId());
            return true;
        }
        if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
        } else {
            response.sendRedirect(request.getContextPath() + "/Call_Center/Welcome.do");
        }
        return false;
    }

    /** Also used by {@link GlobalModelAdvice} on the public pages. */
    public static String tokenFrom(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return header.substring(7).trim();
        }
        if (request.getCookies() != null) {
            for (Cookie c : request.getCookies()) {
                if (COOKIE_NAME.equals(c.getName())) {
                    return c.getValue();
                }
            }
        }
        return null;
    }
}
