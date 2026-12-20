package com.example.portal.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * One row of the {@code userdetails} table. A row can be
 * <ul>
 *   <li>a portal user: {@code login_id} + BCrypt {@code password_hash} (used for JWT login), and/or</li>
 *   <li>a customer: {@code account_no} + {@code full_name} + {@code date_of_birth}; the customer's PDFs are locked
 *       with first four letters of the name + date of birth as DDMMYY (see {@code PdfPasswordPolicy}).</li>
 * </ul>
 */
@Entity
@Table(name = "userdetails")
public class UserDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "login_id", length = 50)
    private String loginId;

    /** BCrypt hash ($2a$/$2b$/$2y$), never the plain password. */
    @Column(name = "password_hash", length = 100)
    private String passwordHash;

    @Column(name = "full_name", length = 100)
    private String fullName;

    @Column(name = "account_no", length = 30)
    private String accountNo;

    /** Part of the PDF password (DDMMYY). */
    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(nullable = false)
    private boolean enabled;

    protected UserDetail() {
    }

    public UserDetail(String loginId, String passwordHash, String fullName,
                      String accountNo, LocalDate dateOfBirth, boolean enabled) {
        this.loginId = loginId;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.accountNo = accountNo;
        this.dateOfBirth = dateOfBirth;
        this.enabled = enabled;
    }

    public Long getId() { return id; }
    public String getLoginId() { return loginId; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public String getAccountNo() { return accountNo; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public boolean isEnabled() { return enabled; }
}
