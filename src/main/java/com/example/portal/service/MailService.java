package com.example.portal.service;

import com.example.portal.entity.Contract;
import com.example.portal.entity.Customer;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * E-mails the selected contract notes (as PDF attachments) to the e-mail address stored for
 * the customer. The recipient is always taken from the database, never from the request,
 * so the feature cannot be used to send mail to arbitrary addresses.
 */
@Service
public class MailService {

    private static final Logger MAIL_LOG = LoggerFactory.getLogger("portal.mail");

    /** Outcome shown to the user. {@code recipient} is masked. */
    public static final class Result {
        private final int documents;
        private final String recipient;

        public Result(int documents, String recipient) {
            this.documents = documents;
            this.recipient = recipient;
        }

        public int getDocuments() {
            return documents;
        }

        public String getRecipient() {
            return recipient;
        }
    }

    private final JavaMailSender mailSender;
    private final ContractService contractService;
    private final ReportService reportService;
    private final SpringTemplateEngine templates;
    private final String brandName;
    private final String from;
    private final int maxAttachments;

    public MailService(JavaMailSender mailSender,
                       ContractService contractService,
                       ReportService reportService,
                       SpringTemplateEngine templates,
                       @Value("${portal.brand-name}") String brandName,
                       @Value("${portal.mail.from}") String from,
                       @Value("${portal.mail.max-attachments:10}") int maxAttachments) {
        this.mailSender = mailSender;
        this.contractService = contractService;
        this.reportService = reportService;
        this.templates = templates;
        this.brandName = brandName;
        this.from = from;
        this.maxAttachments = maxAttachments;
    }

    /**
     * @throws IllegalArgumentException for problems the user can fix (nothing selected, no e-mail on file ...)
     * @throws IllegalStateException    when the message could not be built or the SMTP server failed
     */
    public Result sendContracts(List<Long> contractIds, String requestedBy) {
        if (contractIds == null || contractIds.isEmpty()) {
            throw new IllegalArgumentException("Select at least one document to mail.");
        }
        List<Contract> contracts = contractService.findAllById(contractIds);
        if (contracts.isEmpty()) {
            MAIL_LOG.warn("Mail rejected: none of the selected ids exist ids={}", contractIds);
            throw new IllegalArgumentException("The selected documents were not found.");
        }
        if (contracts.size() > maxAttachments) {
            MAIL_LOG.warn("Mail rejected: {} documents selected, limit is {}", contracts.size(), maxAttachments);
            throw new IllegalArgumentException("You can mail at most " + maxAttachments + " documents at a time.");
        }
        Set<String> accounts = contracts.stream().map(Contract::getAccountNo).collect(Collectors.toSet());
        if (accounts.size() > 1) {
            MAIL_LOG.warn("Mail rejected: documents belong to several accounts {}", accounts);
            throw new IllegalArgumentException("Select documents of a single account.");
        }

        String account = accounts.iterator().next();
        Customer customer = contractService.findCustomer(account)
                .orElseThrow(() -> {
                    MAIL_LOG.warn("Mail rejected: no customer record for account={}", account);
                    return new IllegalArgumentException("No customer record found for this account.");
                });
        String to = customer.getEmail();
        if (to == null || to.trim().isEmpty()) {
            MAIL_LOG.warn("Mail rejected: no e-mail address on file for account={}", account);
            throw new IllegalArgumentException("No e-mail address is on file for this customer.");
        }

        List<String> contractNos = contracts.stream().map(Contract::getContractNo).collect(Collectors.toList());
        MAIL_LOG.info("Preparing e-mail requestedBy={} account={} to={} contracts={}",
                requestedBy, account, mask(to), contractNos);

        long start = System.nanoTime();
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject("Your contract notes (" + contracts.size()
                    + (contracts.size() == 1 ? " document)" : " documents)"));
            helper.setText(body(customer, contracts), htmlBody(customer, contracts));

            for (Contract c : contracts) {
                byte[] pdf = reportService.contractNotePdf(c, c.getDate());
                helper.addAttachment("ContractNote_" + c.getContractNo() + ".pdf",
                        new ByteArrayResource(pdf), "application/pdf");
            }

            mailSender.send(message);
        } catch (MessagingException | MailException e) {
            MAIL_LOG.error("E-mail FAILED requestedBy={} account={} to={} contracts={} reason={}",
                    requestedBy, account, mask(to), contractNos, e.getMessage(), e);
            throw new IllegalStateException("The e-mail could not be sent", e);
        }

        MAIL_LOG.info("E-mail SENT requestedBy={} account={} to={} contracts={} in {} ms",
                requestedBy, account, mask(to), contractNos, (System.nanoTime() - start) / 1_000_000);
        return new Result(contracts.size(), mask(to));
    }

    private String htmlBody(Customer customer, List<Contract> contracts) {
        Context ctx = new Context();
        ctx.setVariable("brandName", brandName);
        ctx.setVariable("customerName", customer.getName());
        ctx.setVariable("contracts", contracts);
        ctx.setVariable("count", contracts.size());
        return templates.process("mail/contract-mail", ctx);
    }

    private static String body(Customer customer, List<Contract> contracts) {
        StringBuilder sb = new StringBuilder();
        sb.append("Dear ").append(customer.getName()).append(",\n\n")
                .append("Please find your requested document(s) attached as PDF.\n"
                        + "The PDF is password protected: open it with the first four letters of your name in capitals followed by your date of birth as DDMMYY.\n\n");
        for (Contract c : contracts) {
            sb.append(" - ").append(c.getDocType())
                    .append(", contract ").append(c.getContractNo())
                    .append(", dated ").append(c.getDate()).append('\n');
        }
        sb.append("\nThis is an automatically generated message. Please do not reply.\n");
        return sb.toString();
    }

    /** jane.doe@example.com -> j*******@example.com (keeps full addresses out of the logs and the UI). */
    static String mask(String email) {
        int at = email.indexOf('@');
        if (at <= 1) {
            return "***" + (at >= 0 ? email.substring(at) : "");
        }
        return email.charAt(0) + stars(at - 1) + email.substring(at);
    }

    private static String stars(int n) {
        StringBuilder sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) {
            sb.append('*');
        }
        return sb.toString();
    }
}
