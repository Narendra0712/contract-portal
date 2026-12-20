package com.example.portal.controller;

import com.example.portal.entity.UserDetail;
import com.example.portal.service.AuthService;
import com.example.portal.service.JwtService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Token endpoint for API clients:
 * {@code POST /api/auth/token {"loginId":"..","password":"..","domain":"DOMAIN1"}} returns a JWT that is then
 * sent as {@code Authorization: Bearer <token>} (it is accepted on every /Call_Center page, for example the PDF URL).
 */
@RestController
public class ApiAuthController {

    private static final Logger AUDIT = LoggerFactory.getLogger("portal.audit");

    public static class TokenRequest {
        @NotBlank private String loginId;
        @NotBlank private String password;
        @NotBlank private String domain;

        public String getLoginId() { return loginId; }
        public void setLoginId(String loginId) { this.loginId = loginId; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getDomain() { return domain; }
        public void setDomain(String domain) { this.domain = domain; }
    }

    private final AuthService authService;
    private final JwtService jwt;

    public ApiAuthController(AuthService authService, JwtService jwt) {
        this.authService = authService;
        this.jwt = jwt;
    }

    @PostMapping("/api/auth/token")
    public ResponseEntity<Map<String, Object>> token(@Valid @RequestBody TokenRequest req) {
        Optional<UserDetail> user = authService.authenticate(req.getLoginId(), req.getPassword(), req.getDomain());
        if (!user.isPresent()) {
            AUDIT.warn("API_LOGIN_FAILED loginId={} domain={}", req.getLoginId(), req.getDomain());
            return ResponseEntity.status(401).build();
        }
        UserDetail u = user.get();
        AUDIT.info("API_LOGIN_SUCCESS loginId={}", u.getLoginId());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("token", jwt.issue(u.getLoginId(), u.getFullName() != null ? u.getFullName() : u.getLoginId(),
                req.getDomain()));
        body.put("tokenType", "Bearer");
        body.put("expiresInSeconds", jwt.getLifetime().getSeconds());
        return ResponseEntity.ok(body);
    }
}
