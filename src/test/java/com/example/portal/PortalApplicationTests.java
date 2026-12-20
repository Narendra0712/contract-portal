package com.example.portal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import jakarta.servlet.http.Cookie;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PortalApplicationTests {

    @Autowired
    MockMvc mvc;

    @Test
    void landingAndLoginPagesRender() throws Exception {
        mvc.perform(get("/Call_Center/")).andExpect(status().isOk());
        mvc.perform(get("/Call_Center/Welcome.do")).andExpect(status().isOk());
    }

    @Test
    void protectedPageRedirectsWhenLoggedOut() throws Exception {
        mvc.perform(get("/Call_Center/login.do")).andExpect(status().is3xxRedirection());
    }

    @Test
    void fullFlowWorks() throws Exception {
        Cookie jwt = TestLogin.cookie(mvc);

        mvc.perform(get("/Call_Center/login.do").cookie(jwt))
                .andExpect(status().isOk());

        mvc.perform(post("/Call_Center/contractnote.do").cookie(jwt)
                        .param("accountNo", "DEMO000001")
                        .param("docType", "Contract Note")
                        .param("fromDate", "01/01/2000")
                        .param("toDate", "31/12/2999"))
                .andExpect(status().isOk())
                .andExpect(view().name("contract-result"));
    }

    @Test
    void badLoginShowsError() throws Exception {
        mvc.perform(post("/Call_Center/authenticate.do")
                        .param("loginId", "x").param("password", "y").param("domain", "DOMAIN1"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }

    @Test
    void loginSetsHttpOnlyJwtCookieAndRedirects() throws Exception {
        mvc.perform(post("/Call_Center/authenticate.do")
                        .param("loginId", "test").param("password", "test123").param("domain", "DOMAIN1"))
                .andExpect(redirectedUrl("/Call_Center/login.do"))
                .andExpect(cookie().exists("portal_token"))
                .andExpect(cookie().httpOnly("portal_token", true));
    }

    @Test
    void disabledUserAndWrongDomainCannotLogIn() throws Exception {
        mvc.perform(post("/Call_Center/authenticate.do")
                        .param("loginId", "disabled").param("password", "test123").param("domain", "DOMAIN1"))
                .andExpect(view().name("login"));
        mvc.perform(post("/Call_Center/authenticate.do")
                        .param("loginId", "test").param("password", "test123").param("domain", "NOPE"))
                .andExpect(view().name("login"));
    }

    @Test
    void forgedOrGarbageTokenIsRejected() throws Exception {
        mvc.perform(get("/Call_Center/login.do").cookie(new Cookie("portal_token", "not.a.jwt")))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/Call_Center/login.do").header("Authorization", "Bearer abc"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void apiTokenWorksAsBearerToken() throws Exception {
        String json = mvc.perform(post("/api/auth/token").contentType("application/json")
                        .content("{\"loginId\":\"test\",\"password\":\"test123\",\"domain\":\"DOMAIN1\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = json.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
        mvc.perform(get("/Call_Center/login.do").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mvc.perform(post("/api/auth/token").contentType("application/json")
                        .content("{\"loginId\":\"demo\",\"password\":\"wrong\",\"domain\":\"DOMAIN1\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void statementListShowsInvoiceDateNumberExchangeAndDownloadLink() throws Exception {
        Cookie jwt = TestLogin.cookie(mvc);

        mvc.perform(get("/Call_Center/ViewStatement.do").param("accountNo", "DEMO000001").cookie(jwt))
                .andExpect(status().isOk())
                .andExpect(view().name("view-statement"))
                .andExpect(model().attribute("statements", org.hamcrest.Matchers.hasSize(4)))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("OTHRDB")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("CN-1001")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("report/contract-note.pdf")));

        mvc.perform(get("/Call_Center/ViewStatement.do").param("accountNo", "NOPE").cookie(jwt))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("No customer found")));
    }

    @Test
    void statementListNeedsLogin() throws Exception {
        mvc.perform(get("/Call_Center/ViewStatement.do")).andExpect(status().is3xxRedirection());
    }
}
