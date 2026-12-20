package com.example.portal.model;

import java.time.LocalDateTime;

/** The logged-in user as read from a valid JWT. */
public class AuthUser {

    private final String loginId;
    private final String name;
    private final LocalDateTime signedInAt;

    public AuthUser(String loginId, String name, LocalDateTime signedInAt) {
        this.loginId = loginId;
        this.name = name;
        this.signedInAt = signedInAt;
    }

    public String getLoginId() { return loginId; }
    public String getName() { return name; }
    public LocalDateTime getSignedInAt() { return signedInAt; }
}
