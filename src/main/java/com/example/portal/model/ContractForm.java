package com.example.portal.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class ContractForm {

    @NotBlank(message = "Account number is required")
    private String accountNo;

    @NotBlank
    private String docType;

    @NotNull(message = "From date is required (dd/MM/yyyy)")
    @DateTimeFormat(pattern = "dd/MM/yyyy")
    private LocalDate fromDate;

    @NotNull(message = "To date is required (dd/MM/yyyy)")
    @DateTimeFormat(pattern = "dd/MM/yyyy")
    private LocalDate toDate;

    public ContractForm() {
    }

    public ContractForm(String docType, LocalDate fromDate, LocalDate toDate) {
        this.docType = docType;
        this.fromDate = fromDate;
        this.toDate = toDate;
    }

    public String getAccountNo() { return accountNo; }
    public void setAccountNo(String accountNo) { this.accountNo = accountNo; }
    public String getDocType() { return docType; }
    public void setDocType(String docType) { this.docType = docType; }
    public LocalDate getFromDate() { return fromDate; }
    public void setFromDate(LocalDate fromDate) { this.fromDate = fromDate; }
    public LocalDate getToDate() { return toDate; }
    public void setToDate(LocalDate toDate) { this.toDate = toDate; }
}
