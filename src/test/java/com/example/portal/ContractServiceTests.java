package com.example.portal;

import com.example.portal.entity.Contract;
import com.example.portal.service.ContractService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class ContractServiceTests {

    @Autowired
    ContractService service;

    @Test
    void contractAndTradesAreReadFromDatabase() {
        Contract c = service.findByContractAndMatch("CN-1001", "M-5001").orElseThrow(IllegalStateException::new);
        assertEquals("DEMO000001", c.getAccountNo());
        assertEquals(3, service.tradesFor(c).size());
        assertTrue(service.findCustomer("DEMO000001").isPresent());
    }

    @Test
    void searchFiltersByAccountTypeAndDateRange() {
        LocalDate today = LocalDate.now();
        List<Contract> notes = service.find("DEMO000001", "Contract Note", today.minusMonths(1), today);
        assertEquals(3, notes.size());
        assertTrue(service.find("NOPE", "Contract Note", today.minusMonths(1), today).isEmpty());
    }
}
