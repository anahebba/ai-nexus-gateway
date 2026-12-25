package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.entity.ConsoleUser;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.repository.AuditEventRepository;
import com.ainexus.nexusgateway.repository.ConsoleUserAppRepository;
import com.ainexus.nexusgateway.repository.ConsoleUserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Tests how an admin adds people and switches them off. */
class ConsoleUserAdminServiceTest {

    private static final String ADMIN = "ananya@example.com";

    private final ConsoleAccess access = mock(ConsoleAccess.class);
    private final ConsoleUserRepository users = mock(ConsoleUserRepository.class);
    private final AuditEventRepository auditEvents = mock(AuditEventRepository.class);
    private final ConsoleUserAdminService service = new ConsoleUserAdminService(access, users,
            mock(ConsoleUserAppRepository.class), auditEvents, new BCryptPasswordEncoder(),
            new TransactionTemplate(mock(PlatformTransactionManager.class)));

    @Test
    void addsAPersonAndWritesDownWhoDidIt() {
        service.addPerson(ADMIN, "ravi@example.com", "DEVELOPER", "a-long-password");

        ArgumentCaptor<ConsoleUser> saved = ArgumentCaptor.forClass(ConsoleUser.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getPasswordHash()).startsWith("$2a$");
        verify(auditEvents).save(ADMIN, "PERSON_ADDED", null, "ravi@example.com", null, "DEVELOPER");
    }

    @Test
    void refusesAShortPasswordAndAnUnknownRole() {
        assertThatThrownBy(() -> service.addPerson(ADMIN, "ravi@example.com", "DEVELOPER", "short"))
                .hasMessage("The password needs 12 to 72 characters");
        assertThatThrownBy(() -> service.addPerson(ADMIN, "ravi@example.com", "BOSS", "a-long-password"))
                .hasMessage("The role must be ADMIN, DEVELOPER, VIEWER or AUDITOR");
        verify(users, never()).save(any());
    }

    @Test
    void onlyAnAdminCanAddPeople() {
        doThrow(new NexusException(403, "NOT_ALLOWED", "Only an admin can do this"))
                .when(access).onlyAdmin("ravi@example.com");

        assertThatThrownBy(() -> service.addPerson("ravi@example.com", "x@example.com", "ADMIN", "a-long-password"))
                .hasMessage("Only an admin can do this");
        verifyNoInteractions(users, auditEvents);
    }

    @Test
    void anAdminCannotSwitchThemselvesOff() {
        when(users.findByEmailIgnoreCase(ADMIN))
                .thenReturn(Optional.of(new ConsoleUser(ADMIN, "hash", "ADMIN")));

        assertThatThrownBy(() -> service.switchOff(ADMIN, ADMIN)).hasMessage("You cannot switch yourself off");
        verify(users, never()).save(any());
    }
}
