package com.example.portal.pdf;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRParameter;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.pdf.JRPdfExporter;
import net.sf.jasperreports.pdf.SimplePdfExporterConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Alternative engine ({@code portal.pdf.engine=jasper}): JasperReports 7.0.6 with
 * {@code reports/contract_note.jrxml}; the PDF exporter encrypts the file with the user password.
 */
@Component
@ConditionalOnProperty(name = "portal.pdf.engine", havingValue = "jasper")
public class JasperPdfRenderer implements PdfRenderer {

    private static final Logger REPORT_LOG = LoggerFactory.getLogger("portal.report");

    private final JasperReport report;

    public JasperPdfRenderer() {
        long start = System.nanoTime();
        try (InputStream in = new ClassPathResource("reports/contract_note.jrxml").getInputStream()) {
            this.report = JasperCompileManager.compileReport(in);
        } catch (IOException | JRException e) {
            REPORT_LOG.error("Unable to compile reports/contract_note.jrxml", e);
            throw new IllegalStateException("Unable to compile reports/contract_note.jrxml", e);
        }
        REPORT_LOG.info("Compiled reports/contract_note.jrxml in {} ms", (System.nanoTime() - start) / 1_000_000);
    }

    @Override
    public byte[] render(ContractNoteData d, String openPassword) {
        Map<String, Object> params = new HashMap<>();
        params.put("BRAND_NAME", d.getBrandName());
        params.put("STATEMENT_DATE", d.getStatementDate());
        params.put("MATCH_ID", d.getMatchId());
        params.put("CONTRACT_NO", d.getContractNo());
        params.put("ACCOUNT_NO", d.getAccountNo());
        params.put("CUSTOMER_NAME", d.getCustomerName());
        params.put("GENERATED_ON", d.getGeneratedOn());
        params.put(JRParameter.REPORT_LOCALE, Locale.ENGLISH);
        try {
            JasperPrint print = JasperFillManager.fillReport(
                    report, params, new JRBeanCollectionDataSource(d.getTrades()));

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            JRPdfExporter exporter = new JRPdfExporter();
            exporter.setExporterInput(new SimpleExporterInput(print));
            exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(out));
            SimplePdfExporterConfiguration cfg = new SimplePdfExporterConfiguration();
            cfg.setEncrypted(true);
            cfg.set128BitKey(true);
            cfg.setUserPassword(openPassword);
            cfg.setOwnerPassword(UUID.randomUUID().toString());
            exporter.setConfiguration(cfg);
            exporter.exportReport();
            return out.toByteArray();
        } catch (JRException e) {
            REPORT_LOG.error("PDF generation failed contractNo={} matchId={}", d.getContractNo(), d.getMatchId(), e);
            throw new IllegalStateException("PDF generation failed", e);
        }
    }
}
