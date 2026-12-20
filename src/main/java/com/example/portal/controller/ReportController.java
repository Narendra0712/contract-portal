package com.example.portal.controller;

import com.example.portal.model.StatementRequest;
import com.example.portal.pdf.MissingPdfPasswordException;
import com.example.portal.service.ContractService;
import com.example.portal.service.ReportService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Optional;

@Controller
@RequestMapping("/Call_Center")
public class ReportController {

    private static final Logger AUDIT = LoggerFactory.getLogger("portal.audit");

    private final ReportService reportService;
    private final ContractService contractService;

    public ReportController(ReportService reportService, ContractService contractService) {
        this.reportService = reportService;
        this.contractService = contractService;
    }

    /** Form where the user enters statement date, match id and contract number. */
    @GetMapping("/statement.do")
    public String form(Model model) {
        model.addAttribute("req", new StatementRequest(LocalDate.now()));
        return "statement-form";
    }

    /** Validates the form; on success the page shows an inline PDF preview + download button. */
    @PostMapping("/statement.do")
    public String preview(@Valid @ModelAttribute("req") StatementRequest req,
                          BindingResult binding,
                          Model model) {
        if (!binding.hasErrors()
                && !contractService.findByContractAndMatch(req.getContractNo(), req.getMatchId()).isPresent()) {
            binding.reject("notFound", "No contract found for the given Match Id and Contract Number.");
        }
        model.addAttribute("generated", !binding.hasErrors());
        return "statement-form";
    }

    /**
     * Returns the generated PDF.
     * Example: /Call_Center/report/contract-note.pdf?statementDate=13/12/2026&matchId=M-5001&contractNo=CN-1001
     * Add &disposition=attachment to force a download instead of showing it inline.
     */
    @GetMapping("/report/contract-note.pdf")
    public ResponseEntity<byte[]> contractNotePdf(@Valid @ModelAttribute StatementRequest req,
                                                  BindingResult binding,
                                                  @RequestParam(defaultValue = "inline") String disposition) {
        if (binding.hasErrors()) {
            AUDIT.warn("PDF_REJECTED invalid parameters errors={}", binding.getErrorCount());
            return ResponseEntity.badRequest().build();
        }
        AUDIT.info("PDF_REQUEST contractNo={} matchId={} statementDate={} disposition={}",
                req.getContractNo(), req.getMatchId(), req.getStatementDate(), disposition);
        Optional<byte[]> generated;
        try {
            generated = reportService.contractNotePdf(req);
        } catch (MissingPdfPasswordException e) {
            AUDIT.warn("PDF_REFUSED contractNo={} reason={}", req.getContractNo(), e.getMessage());
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .contentType(MediaType.TEXT_PLAIN)
                    .body(e.getMessage().getBytes(StandardCharsets.UTF_8));
        }
        return generated
                .map(pdf -> {
                    String fileName = "ContractNote_" + req.getContractNo() + ".pdf"; // contractNo is pattern-validated
                    ContentDisposition cd = ("attachment".equalsIgnoreCase(disposition)
                            ? ContentDisposition.attachment()
                            : ContentDisposition.inline())
                            .filename(fileName).build();
                    return ResponseEntity.ok()
                            .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
                            .contentType(MediaType.APPLICATION_PDF)
                            .contentLength(pdf.length)
                            .body(pdf);
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
