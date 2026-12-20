package com.example.portal.model;

import java.time.LocalDateTime;

public class OtpLogEntry {

    private final String loginId;
    private final LocalDateTime time;
    private final String status;

    public OtpLogEntry(String loginId, LocalDateTime time, String status) {
        this.loginId = loginId;
        this.time = time;
        this.status = status;
    }

    public String getLoginId() {
        return loginId;
    }

    public LocalDateTime getTime() {
        return time;
    }

    public String getStatus() {
        return status;
    }
}
