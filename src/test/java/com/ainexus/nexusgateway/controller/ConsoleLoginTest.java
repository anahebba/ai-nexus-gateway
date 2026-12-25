package com.ainexus.nexusgateway.controller;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ainexus.nexusgateway.config.SecurityConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Logs in for real through Spring Security, with a pretend user and no database. */
@WebMvcTest(ConsoleUserController.class)
@Import(SecurityConfig.class)
class ConsoleLoginTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @MockitoBean
    private UserDetailsService users;

    @BeforeEach
    void setUp() {
        when(users.loadUserByUsername(anyString())).thenThrow(new UsernameNotFoundException("No such user"));
        doAnswer(call -> User.withUsername("ananya@example.com")
                        .password(passwordEncoder.encode("a-long-password")).roles("ADMIN").build())
                .when(users).loadUserByUsername("ananya@example.com");
    }

    @Test
    void refusesSomebodyWhoIsNotLoggedIn() throws Exception {
        mvc.perform(get("/v1/console/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void remembersThePersonAfterTheLogin() throws Exception {
        MockHttpSession session = (MockHttpSession) logIn("ananya@example.com", "a-long-password")
                .andExpect(status().isNoContent())
                .andReturn().getRequest().getSession(false);

        mvc.perform(get("/v1/console/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ananya@example.com"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void saysTheSameForAWrongPasswordAndAnUnknownEmail() throws Exception {
        logIn("ananya@example.com", "wrong").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Email or password is wrong"));
        logIn("stranger@example.com", "wrong").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Email or password is wrong"));
    }

    @Test
    void refusesALoginSentByAnotherWebsite() throws Exception {
        mvc.perform(post("/v1/console/login")
                        .param("email", "ananya@example.com").param("password", "a-long-password"))
                .andExpect(status().isForbidden());
    }

    @Test
    void anAddressThatNobodyOpenedIsClosed() throws Exception {
        mvc.perform(get("/v1/something-new")).andExpect(status().isForbidden());
    }

    private ResultActions logIn(String email, String password) throws Exception {
        return mvc.perform(post("/v1/console/login").with(csrf())
                .param("email", email).param("password", password));
    }
}
