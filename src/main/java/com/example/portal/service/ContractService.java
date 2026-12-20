package com.example.portal.service;

import com.example.portal.entity.Contract;
import com.example.portal.entity.Customer;
import com.example.portal.entity.Trade;
import com.example.portal.model.OtpLogEntry;
import com.example.portal.repository.ContractRepository;
import com.example.portal.repository.CustomerRepository;
import com.example.portal.repository.TradeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Reads customers, contracts and trade lines from the database. */
@Service
@Transactional(readOnly = true)
public class ContractService {

    public static final List<String> DOC_TYPES = Collections.unmodifiableList(Arrays.asList(
            "Annual Global Transaction Statement",
            "Contract Note"));

    private final CustomerRepository customers;
    private final ContractRepository contracts;
    private final TradeRepository trades;

    public ContractService(CustomerRepository customers, ContractRepository contracts, TradeRepository trades) {
        this.customers = customers;
        this.contracts = contracts;
        this.trades = trades;
    }

    public Optional<Customer> findCustomer(String accountNo) {
        if (accountNo == null || accountNo.trim().isEmpty()) {
            return Optional.empty();
        }
        return customers.findById(accountNo.trim());
    }

    public List<Contract> find(String accountNo, String docType, LocalDate from, LocalDate to) {
        String acc = accountNo == null ? "" : accountNo.trim();
        return contracts.findByAccountNoIgnoreCaseAndDocTypeAndDateBetweenOrderByDateDesc(acc, docType, from, to);
    }

    /** Every statement / contract note of an account, newest first (the "Statement On Demand" list). */
    public List<Contract> statementsFor(String accountNo) {
        String acc = accountNo == null ? "" : accountNo.trim();
        return acc.isEmpty() ? Collections.<Contract>emptyList()
                : contracts.findByAccountNoIgnoreCaseOrderByDateDescIdDesc(acc);
    }

    public List<Contract> findAllById(List<Long> ids) {
        return contracts.findAllById(ids);
    }

    /** Looks a contract up by the two identifiers the front end sends. */
    public Optional<Contract> findByContractAndMatch(String contractNo, String matchId) {
        return contracts.findByContractNoIgnoreCaseAndMatchIdIgnoreCase(contractNo, matchId);
    }

    /** Trade lines that fill the PDF table. */
    public List<Trade> tradesFor(Contract contract) {
        return trades.findByContractIdOrderByIdAsc(contract.getId());
    }

    /** Still demo data - move to a table if you need real OTP history. */
    public List<OtpLogEntry> otpLogs(String loginId) {
        LocalDateTime now = LocalDateTime.now();
        return Arrays.asList(
                new OtpLogEntry(loginId, now.minusHours(1), "VERIFIED"),
                new OtpLogEntry(loginId, now.minusDays(1), "VERIFIED"),
                new OtpLogEntry(loginId, now.minusDays(3), "EXPIRED"));
    }
}
