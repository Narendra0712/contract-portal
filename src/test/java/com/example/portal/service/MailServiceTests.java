package com.example.portal.service;

import com.example.portal.entity.Contract;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class MailServiceTests {

    @MockBean
    JavaMailSender mailSender;

    @Autowired
    MailService mailService;

    @Autowired
    ContractService contractService;

    @BeforeEach
    void stubMimeMessage() {
        when(mailSender.createMimeMessage()).thenAnswer(i -> new MimeMessage((Session) null));
    }

    private long idOf(String contractNo, String matchId) {
        Contract c = contractService.findByContractAndMatch(contractNo, matchId).orElseThrow(IllegalStateException::new);
        return c.getId();
    }

    @Test
    void sendsOneMailWithPdfAttachmentsToTheAddressOnFile() throws Exception {
        MailService.Result result = mailService.sendContracts(
                Arrays.asList(idOf("CN-1001", "M-5001"), idOf("CN-1002", "M-5002")), "tester");

        assertEquals(2, result.getDocuments());
        assertEquals("s**************@example.com", result.getRecipient());

        ArgumentCaptor<MimeMessage> sent = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(sent.capture());
        MimeMessage m = sent.getValue();
        m.saveChanges();
        assertEquals("sample.customer@example.com", m.getAllRecipients()[0].toString());
        assertTrue(m.getContent() instanceof MimeMultipart);
    }

    @Test
    void rejectsEmptySelectionWithoutSending() {
        assertThrows(IllegalArgumentException.class, () -> mailService.sendContracts(Collections.<Long>emptyList(), "tester"));
        assertThrows(IllegalArgumentException.class, () -> mailService.sendContracts(null, "tester"));
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void rejectsUnknownIds() {
        assertThrows(IllegalArgumentException.class, () -> mailService.sendContracts(Collections.singletonList(999_999L), "tester"));
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void smtpFailureBecomesIllegalState() {
        doThrow(new MailSendException("smtp down")).when(mailSender).send(any(MimeMessage.class));
        assertThrows(IllegalStateException.class,
                () -> mailService.sendContracts(Collections.singletonList(idOf("CN-1001", "M-5001")), "tester"));
    }

    @Test
    void masksAddresses() {
        assertEquals("j*******@example.com", MailService.mask("jane.doe@example.com"));
        assertEquals("***@example.com", MailService.mask("a@example.com"));
    }
}
