package com.example.portal.repository;

import com.example.portal.entity.Contract;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ContractRepository extends JpaRepository<Contract, Long> {

    Optional<Contract> findByContractNoIgnoreCaseAndMatchIdIgnoreCase(String contractNo, String matchId);

    List<Contract> findByAccountNoIgnoreCaseOrderByDateDescIdDesc(String accountNo);

    List<Contract> findByAccountNoIgnoreCaseAndDocTypeAndDateBetweenOrderByDateDesc(
            String accountNo, String docType, LocalDate from, LocalDate to);
}
