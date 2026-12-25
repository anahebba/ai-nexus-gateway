package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.entity.ConsoleUser;
import com.ainexus.nexusgateway.repository.AuditEventRepository;
import com.ainexus.nexusgateway.repository.ConsoleUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Tests that Ravi can change his own password, but only when he knows the current one. */
class OwnPasswordServiceTest {

    private static final String RAVI = "ravi@example.com";

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final ConsoleUser ravi = new ConsoleUser(RAVI, encoder.encode("ravi-start-2026"), "DEVELOPER");
    private final ConsoleAccess access = mock(ConsoleAccess.class);
    private final ConsoleUserRepository users = mock(ConsoleUserRepository.class);
    private final OwnPasswordService service = new OwnPasswordService(access, users,
            mock(AuditEventRepository.class), encoder,
            new TransactionTemplate(mock(PlatformTransactionManager.class)));

    @BeforeEach
    void setUp() {
        when(access.activePerson(RAVI)).thenReturn(ravi);
    }

    @Test
    void savesAHashOfTheNewPassword() {
        service.change(RAVI, "ravi-start-2026", "only-ravi-knows");

        assertThat(encoder.matches("only-ravi-knows", ravi.getPasswordHash())).isTrue();
    }

    @Test
    void refusesAWrongCurrentPasswordAndAShortNewOne() {
        assertThatThrownBy(() -> service.change(RAVI, "wrong", "only-ravi-knows"))
                .hasMessage("The current password is wrong");
        assertThatThrownBy(() -> service.change(RAVI, "ravi-start-2026", "short"))
                .hasMessage("The password needs 12 to 72 characters");
        verifyNoInteractions(users);
    }
}
