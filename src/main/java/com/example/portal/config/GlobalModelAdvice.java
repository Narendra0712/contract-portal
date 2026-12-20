package com.example.portal.config;

import com.example.portal.model.AuthUser;
import com.example.portal.service.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.time.format.DateTimeFormatter;

/** Makes brand name, user name and last-login text available to every template. */
@ControllerAdvice
public class GlobalModelAdvice {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String brandName;
    private final String theme;
    private final String logoUrl;

    private final JwtService jwt;

    public GlobalModelAdvice(@Value("${portal.brand-name}") String brandName,
                             @Value("${portal.theme:banner}") String theme,
                             @Value("${portal.logo-url:}") String logoUrl,
                             JwtService jwt) {
        this.jwt = jwt;
        this.brandName = brandName;
        // only a path inside this app (for example /img/logo.png) is accepted
        this.logoUrl = logoUrl != null && logoUrl.matches("/[A-Za-z0-9_./-]{1,100}") ? logoUrl : "";
        // only simple names are accepted, so the value can never point outside /css/themes/
        this.theme = theme != null && theme.matches("[a-z0-9-]{1,30}") ? theme : "banner";
    }

    /** Name of the optional theme stylesheet (css/themes/NAME.css); "default" = base design only; banner is the default. */
    @ModelAttribute("theme")
    public String theme() {
        return theme;
    }

    /** Optional logo image of the brand (portal.logo-url); empty = text brand mark. */
    @ModelAttribute("logoUrl")
    public String logoUrl() {
        return logoUrl;
    }

    @ModelAttribute("brandName")
    public String brandName() {
        return brandName;
    }

    @ModelAttribute("userName")
    public String userName(HttpServletRequest request) {
        AuthUser u = user(request);
        return u == null ? null : u.getName();
    }

    @ModelAttribute("lastLoginText")
    public String lastLoginText(HttpServletRequest request) {
        AuthUser u = user(request);
        return u == null ? "-" : u.getSignedInAt().format(FMT);
    }

    /** The user set by AuthInterceptor, or - on the public pages - read from the JWT cookie. */
    private AuthUser user(HttpServletRequest request) {
        Object u = request.getAttribute(AuthInterceptor.USER_ATTR);
        if (u instanceof AuthUser) {
            return (AuthUser) u;
        }
        return jwt.parse(AuthInterceptor.tokenFrom(request)).orElse(null);
    }
}
