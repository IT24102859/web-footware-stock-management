package com.example.webfootware;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityRegressionTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void loginFormExposesCsrfToken() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"_csrf\"")));
    }

    @Test
    @WithMockUser(roles = "IT_TECHNICIAN")
    void stateChangingRequestWithInvalidCsrfIsRejected() throws Exception {
        mvc.perform(post("/management/products/999999/status")
                        .with(csrf().useInvalidToken())
                        .param("status", "ACTIVE"))
                .andExpect(status().isForbidden());
    }

    @Test
    void accessDeniedPageRetainsForbiddenStatus() throws Exception {
        mvc.perform(get("/access-denied").with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));
    }

    @Test
    @WithMockUser(authorities = {"SETTINGS_VIEW", "SETTINGS_EDIT"})
    void settingsPageRenders() throws Exception {
        mvc.perform(get("/settings"))
                .andExpect(status().isOk())
                .andExpect(view().name("settings/index"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Business Settings")));
    }
}
