package com.example.portal.pdf;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.UUID;

/**
 * Default engine ({@code portal.pdf.engine=html}): fills {@code templates/pdf/contract-note.html}
 * with Thymeleaf variables, converts the HTML to PDF and encrypts it (AES, user password).
 */
@Component
@ConditionalOnProperty(name = "portal.pdf.engine", havingValue = "html", matchIfMissing = true)
public class HtmlPdfRenderer implements PdfRenderer {

    private final SpringTemplateEngine templates;

    public HtmlPdfRenderer(SpringTemplateEngine templates) {
        this.templates = templates;
    }

    @Override
    public byte[] render(ContractNoteData data, String openPassword) {
        Context ctx = new Context();
        ctx.setVariable("d", data);
        String html = templates.process("pdf/contract-note", ctx);

        try {
            ByteArrayOutputStream plain = new ByteArrayOutputStream();
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(html, null);
            builder.toStream(plain);
            builder.run();

            try (PDDocument doc = PDDocument.load(plain.toByteArray());
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                // random owner password: nobody can lift the protection without the key
                StandardProtectionPolicy policy = new StandardProtectionPolicy(
                        UUID.randomUUID().toString(), openPassword, new AccessPermission());
                policy.setEncryptionKeyLength(256);
                policy.setPreferAES(true);
                doc.protect(policy);
                doc.save(out);
                return out.toByteArray();
            }
        } catch (IOException e) {
            throw new IllegalStateException("PDF generation failed", e);
        } catch (RuntimeException e) {
            throw new IllegalStateException("PDF generation failed", e);
        }
    }
}
