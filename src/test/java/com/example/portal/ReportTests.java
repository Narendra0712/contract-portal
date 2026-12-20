package com.example.portal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import jakarta.servlet.http.Cookie;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReportTests {

    @Autowired
    MockMvc mvc;

    Cookie jwt;

    @BeforeEach
    void login() throws Exception {
        jwt = TestLogin.cookie(mvc);
    }

    @Test
    void pdfIsGeneratedFromParameters() throws Exception {
        MvcResult res = mvc.perform(get("/Call_Center/report/contract-note.pdf").cookie(jwt)
                        .param("statementDate", "13/12/2026")
                        .param("matchId", "M-5001")
                        .param("contractNo", "CN-1001"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PDF))
                .andReturn();

        byte[] body = res.getResponse().getContentAsByteArray();
        assertTrue(new String(body, 0, 4, StandardCharsets.US_ASCII).equals("%PDF"));
    }

    @Test
    void unknownContractIs404() throws Exception {
        mvc.perform(get("/Call_Center/report/contract-note.pdf").cookie(jwt)
                        .param("statementDate", "13/12/2026")
                        .param("matchId", "M-0000")
                        .param("contractNo", "CN-0000"))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidParametersAre400() throws Exception {
        mvc.perform(get("/Call_Center/report/contract-note.pdf").cookie(jwt)
                        .param("statementDate", "13/12/2026")
                        .param("matchId", "<script>")
                        .param("contractNo", "CN-1001"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void formPreviewShowsPdfFrameOnSuccess() throws Exception {
        mvc.perform(post("/Call_Center/statement.do").cookie(jwt)
                        .param("statementDate", "13/12/2026")
                        .param("matchId", "M-5001")
                        .param("contractNo", "CN-1001"))
                .andExpect(status().isOk())
                .andExpect(view().name("statement-form"))
                .andExpect(model().attribute("generated", true));
    }

    @Test
    void pdfRequiresLogin() throws Exception {
        mvc.perform(get("/Call_Center/report/contract-note.pdf")
                        .param("statementDate", "13/12/2026")
                        .param("matchId", "M-5001")
                        .param("contractNo", "CN-1001"))
                .andExpect(status().is3xxRedirection());
    }

    private byte[] pdf(String matchId, String contractNo) throws Exception {
        return mvc.perform(get("/Call_Center/report/contract-note.pdf").cookie(jwt)
                        .param("statementDate", "13/12/2026").param("matchId", matchId).param("contractNo", contractNo))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
    }

    @Test
    void pdfIsLockedWithFirstFourLettersOfNamePlusDobFromUserdetails() throws Exception {
        byte[] body = pdf("M-5001", "CN-1001");
        assertThrows(InvalidPasswordException.class, () -> PDDocument.load(body).close());
        assertThrows(InvalidPasswordException.class, () -> PDDocument.load(body, "wrong").close());
        try (PDDocument doc = PDDocument.load(body, "SAMP150690")) {
            assertTrue(doc.isEncrypted());
            String text = new PDFTextStripper().getText(doc);
            assertTrue(text.contains("CN-1001"), text);
            assertTrue(text.contains("M-5001"), text);
            assertTrue(text.contains("Sample Customer"), text);
            assertTrue(text.contains("DEMO-ALPHA"), text);
        }
    }

    @Test
    void noPdfIsProducedWhenCustomerHasNoUserdetailsRow() throws Exception {
        mvc.perform(get("/Call_Center/report/contract-note.pdf").cookie(jwt)
                        .param("statementDate", "13/12/2026")
                        .param("matchId", "M-6001").param("contractNo", "CN-2001"))
                .andExpect(status().isConflict());
    }
}
