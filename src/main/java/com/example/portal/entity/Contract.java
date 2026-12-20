package com.example.portal.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;

@Entity
@Table(name = "contracts",
        uniqueConstraints = @UniqueConstraint(name = "uk_contract_match", columnNames = {"contract_no", "match_id"}),
        indexes = @Index(name = "idx_contract_search", columnList = "account_no,doc_type,contract_date"))
public class Contract {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_no", nullable = false, length = 30)
    private String accountNo;

    @Column(name = "doc_type", nullable = false, length = 60)
    private String docType;

    @Column(name = "contract_date", nullable = false)
    private LocalDate date;

    @Column(name = "contract_no", nullable = false, length = 30)
    private String contractNo;

    @Column(name = "match_id", nullable = false, length = 30)
    private String matchId;

    /** Exchange / segment code shown in the statement list (for example OTHRDB). May be empty. */
    @Column(name = "exchange", length = 20)
    private String exchange;

    protected Contract() {
    }

    public Contract(String accountNo, String docType, LocalDate date, String contractNo, String matchId) {
        this.accountNo = accountNo;
        this.docType = docType;
        this.date = date;
        this.contractNo = contractNo;
        this.matchId = matchId;
    }

    public Long getId() { return id; }
    public String getAccountNo() { return accountNo; }
    public String getDocType() { return docType; }
    public LocalDate getDate() { return date; }
    public String getContractNo() { return contractNo; }
    public String getMatchId() { return matchId; }
    public String getExchange() { return exchange; }
}
