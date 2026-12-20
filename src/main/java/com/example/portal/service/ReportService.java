package com.example.portal.service;

import com.example.portal.entity.Contract;
import com.example.portal.entity.Customer;
import com.example.portal.entity.Trade;
import com.example.portal.model.StatementRequest;
import com.example.portal.pdf.ContractNoteData;
import com.example.portal.pdf.MissingPdfPasswordException;
import com.example.portal.pdf.PdfRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * Loads contract, customer and trade lines from MySQL, builds the customer's PDF password (first four letters of the name + date of birth as DDMMYY)
 * from the {@code userdetails} table and asks the configured {@link PdfRenderer} for a password-protected PDF.
 */
@Service
public class ReportService {

    private static final Logger REPORT_LOG = LoggerFactory.getLogger("portal.report");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ContractService contractService;
    private final AuthService authService;
    private final PdfRenderer renderer;
    private final String brandName;

    public ReportService(ContractService contractService,
                         AuthService authService,
                         PdfRenderer renderer,
                         @Value("${portal.brand-name}") String brandName) {
        this.contractService = contractService;
        this.authService = authService;
        this.renderer = renderer;
        this.brandName = brandName;
    }

    /**
     * @return the PDF bytes, or empty if no contract matches the contract number + match id.
     * @throws MissingPdfPasswordException if the customer has no PDF password on file
     */
    public Optional<byte[]> contractNotePdf(StatementRequest req) {
        Optional<Contract> contract = contractService.findByContractAndMatch(req.getContractNo(), req.getMatchId());
        if (!contract.isPresent()) {
            REPORT_LOG.warn("PDF requested for unknown contract contractNo={} matchId={}",
                    req.getContractNo(), req.getMatchId());
        }
        return contract.map(c -> contractNotePdf(c, req.getStatementDate()));
    }

    /** Builds the protected PDF for a contract that is already loaded (also used by the e-mail feature). */
    public byte[] contractNotePdf(Contract contract, LocalDate statementDate) {
        long start = System.nanoTime();
        String password = authService.pdfPasswordFor(contract.getAccountNo()).orElseThrow(() -> {
            REPORT_LOG.warn("PDF refused: name/date of birth missing in userdetails for account={}", contract.getAccountNo());
            return new MissingPdfPasswordException(contract.getAccountNo());
        });
        Customer customer = contractService.findCustomer(contract.getAccountNo()).orElse(null);
        List<Trade> tradeLines = contractService.tradesFor(contract);
        BigDecimal total = BigDecimal.ZERO;
        for (Trade t : tradeLines) {
            total = total.add(t.getAmount());
        }

        ContractNoteData data = new ContractNoteData(
                brandName,
                statementDate.format(DATE_FMT),
                contract.getMatchId(),
                contract.getContractNo(),
                contract.getAccountNo(),
                customer == null ? "-" : customer.getName(),
                LocalDateTime.now().format(TS_FMT),
                tradeLines,
                total);

        byte[] pdf = renderer.render(data, password);
        REPORT_LOG.info("Protected PDF generated engine={} contractNo={} matchId={} statementDate={} tradeLines={} bytes={} in {} ms",
                renderer.getClass().getSimpleName(), contract.getContractNo(), contract.getMatchId(),
                statementDate, tradeLines.size(), pdf.length, (System.nanoTime() - start) / 1_000_000);
        return pdf;
    }
}
