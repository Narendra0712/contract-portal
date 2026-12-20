package com.example.portal.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "customers")
public class Customer {

    @Id
    @Column(name = "account_no", length = 30)
    private String accountNo;

    @Column(nullable = false)
    private String name;

    private String email;

    protected Customer() {
    }

    public Customer(String accountNo, String name, String email) {
        this.accountNo = accountNo;
        this.name = name;
        this.email = email;
    }

    public String getAccountNo() { return accountNo; }
    public String getName() { return name; }
    public String getEmail() { return email; }
}
