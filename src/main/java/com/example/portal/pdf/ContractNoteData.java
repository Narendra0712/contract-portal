package com.example.portal.pdf;

import com.example.portal.entity.Trade;

import java.math.BigDecimal;
import java.util.List;

/** Everything a PDF renderer needs; all values were loaded from the database. */
public class ContractNoteData {

    private final String brandName;
    private final String statementDate;
    private final String matchId;
    private final String contractNo;
    private final String accountNo;
    private final String customerName;
    private final String generatedOn;
    private final List<Trade> trades;
    private final BigDecimal total;

    public ContractNoteData(String brandName, String statementDate, String matchId, String contractNo,
                            String accountNo, String customerName, String generatedOn,
                            List<Trade> trades, BigDecimal total) {
        this.brandName = brandName;
        this.statementDate = statementDate;
        this.matchId = matchId;
        this.contractNo = contractNo;
        this.accountNo = accountNo;
        this.customerName = customerName;
        this.generatedOn = generatedOn;
        this.trades = trades;
        this.total = total;
    }

    public String getBrandName() { return brandName; }
    public String getStatementDate() { return statementDate; }
    public String getMatchId() { return matchId; }
    public String getContractNo() { return contractNo; }
    public String getAccountNo() { return accountNo; }
    public String getCustomerName() { return customerName; }
    public String getGeneratedOn() { return generatedOn; }
    public List<Trade> getTrades() { return trades; }
    public BigDecimal getTotal() { return total; }
}
