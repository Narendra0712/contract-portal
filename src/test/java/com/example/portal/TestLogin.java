package com.example.portal;

import jakarta.servlet.http.Cookie;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Logs in through the real form and returns the JWT cookie for later requests. */
final class TestLogin {

    private TestLogin() {
    }

    static Cookie cookie(MockMvc mvc) throws Exception {
        Cookie c = mvc.perform(post("/Call_Center/authenticate.do")
                        .param("loginId", "test").param("password", "test123").param("domain", "DOMAIN1"))
                .andReturn().getResponse().getCookie("portal_token");
        if (c == null) {
            throw new IllegalStateException("login did not return a JWT cookie");
        }
        return c;
    }
}
