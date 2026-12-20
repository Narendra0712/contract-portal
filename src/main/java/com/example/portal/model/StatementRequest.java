package com.example.portal.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Parameters sent from the front end to generate the contract-note PDF. */
public class StatementRequest {

    @NotNull(message = "Statement date is required (dd/MM/yyyy)")
    @DateTimeFormat(pattern = "dd/MM/yyyy")
    private LocalDate statementDate;

    @NotBlank(message = "Match id is required")
    @Pattern(regexp = "[A-Za-z0-9_-]{1,30}", message = "Match id may contain letters, digits, '-' and '_' only")
    private String matchId;

    @NotBlank(message = "Contract number is required")
    @Pattern(regexp = "[A-Za-z0-9_-]{1,30}", message = "Contract number may contain letters, digits, '-' and '_' only")
    private String contractNo;

    public StatementRequest() {
    }

    public StatementRequest(LocalDate statementDate) {
        this.statementDate = statementDate;
    }

    public LocalDate getStatementDate() { return statementDate; }
    public void setStatementDate(LocalDate statementDate) { this.statementDate = statementDate; }
    public String getMatchId() { return matchId; }
    public void setMatchId(String matchId) { this.matchId = matchId; }
    public String getContractNo() { return contractNo; }
    public void setContractNo(String contractNo) { this.contractNo = contractNo; }
}
