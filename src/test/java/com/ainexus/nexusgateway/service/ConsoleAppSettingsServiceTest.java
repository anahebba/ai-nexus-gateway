package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.repository.ApplicationRepository;
import com.ainexus.nexusgateway.repository.AuditEventRepository;
import com.ainexus.nexusgateway.repository.PromptSetupRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Tests who may change a prompt or a budget, and what happens when two people change it together. */
class ConsoleAppSettingsServiceTest {

    private static final String ANANYA = "ananya@example.com";
    private static final BigDecimal FIVE = new BigDecimal("5");
    private static final BigDecimal TEN = new BigDecimal("10");

    private final UUID appId = UUID.randomUUID();
    private final ConsoleAccess access = mock(ConsoleAccess.class);
    private final PromptVersionAdminService prompts = mock(PromptVersionAdminService.class);
    private final ApplicationRepository apps = mock(ApplicationRepository.class);
    private final AuditEventRepository auditEvents = mock(AuditEventRepository.class);
    private final ConsoleAppSettingsService service = new ConsoleAppSettingsService(access,
            mock(PromptSetupRepository.class), prompts, apps, auditEvents,
            new TransactionTemplate(mock(PlatformTransactionManager.class)));

    @BeforeEach
    void setUp() {
        Application app = mock(Application.class);
        when(app.getId()).thenReturn(appId);
        when(access.appOf(ANANYA, "salary-app")).thenReturn(app);
    }

    @Test
    void savesTheBudgetAndWhoChangedIt() {
        when(apps.changeBudget(appId, FIVE, TEN)).thenReturn(1);

        service.changeBudget(ANANYA, "salary-app", FIVE, TEN);

        verify(auditEvents).save(ANANYA, "BUDGET_CHANGED", "salary-app", "monthly budget", "$5.00", "$10.00");
    }

    @Test
    void refusesTheSecondOfTwoPeopleWhoChangeItTogether() {
        when(apps.changeBudget(appId, FIVE, TEN)).thenReturn(0);

        assertThatThrownBy(() -> service.changeBudget(ANANYA, "salary-app", FIVE, TEN))
                .hasMessageContaining("Somebody else has just changed this budget");
        verifyNoInteractions(auditEvents);
    }

    @Test
    void refusesABudgetThatMakesNoSense() {
        for (String wrong : new String[] {"-1", "1001", "5.001"}) {
            assertThatThrownBy(() -> service.changeBudget(ANANYA, "salary-app", FIVE, new BigDecimal(wrong)))
                    .hasMessageContaining("from 0 to 1000 dollars");
        }
        verify(apps, never()).changeBudget(any(), any(), any());
    }

    @Test
    void aViewerCannotSwitchAPrompt() {
        doThrow(new NexusException(403, "NOT_ALLOWED", "You can look, but not change anything"))
                .when(access).notReader("meera@example.com");

        assertThatThrownBy(() -> service.switchPrompt("meera@example.com", "salary-app", "greet", 1))
                .hasMessage("You can look, but not change anything");
        verify(prompts, never()).switchVersion(anyString(), anyString(), anyString(), anyInt());
    }
}
