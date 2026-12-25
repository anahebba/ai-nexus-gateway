package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.entity.ConsoleUser;
import com.ainexus.nexusgateway.repository.ConsoleUserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Tests when the first admin is made, and that the password itself is never saved. */
class FirstAdminCreatorTest {

    private final ConsoleUserRepository users = mock(ConsoleUserRepository.class);
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();

    @Test
    void savesAnAdminWithAHashAndNotThePassword() {
        start("a-long-password");

        ArgumentCaptor<ConsoleUser> saved = ArgumentCaptor.forClass(ConsoleUser.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getRole()).isEqualTo("ADMIN");
        assertThat(saved.getValue().getPasswordHash()).doesNotContain("a-long-password");
        assertThat(encoder.matches("a-long-password", saved.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void doesNothingWhenSomebodyCanAlreadyLogIn() {
        when(users.count()).thenReturn(1L);

        start("a-long-password");

        verify(users, never()).save(any());
    }

    @Test
    void refusesAShortPassword() {
        start("short");

        verify(users, never()).save(any());
    }

    private void start(String password) {
        new FirstAdminCreator(users, encoder, "ananya@example.com", password).run(null);
    }
}
