package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.dto.ModelChoice;
import com.ainexus.nexusgateway.dto.NewAiJob;
import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.repository.AppRegistrationRepository;
import com.ainexus.nexusgateway.repository.AuditEventRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Tests that an app gets a safe key, and that wrong names and models are refused. */
class AppRegistrationServiceTest {

    private static final String ADMIN = "ananya@example.com";

    private final UUID appId = UUID.randomUUID();
    private final ConsoleAccess access = mock(ConsoleAccess.class);
    private final AppRegistrationRepository registrations = mock(AppRegistrationRepository.class);
    private final AuditEventRepository auditEvents = mock(AuditEventRepository.class);
    private final AppRegistrationService service = new AppRegistrationService(access, registrations, auditEvents,
            mock(UseCaseSetupService.class), new TransactionTemplate(mock(PlatformTransactionManager.class)));

    @BeforeEach
    void setUp() {
        Application app = mock(Application.class);
        when(app.getId()).thenReturn(appId);
        when(access.appOf(ADMIN, "job-app")).thenReturn(app);
        when(registrations.findModels()).thenReturn(
                List.of(new ModelChoice("ANTHROPIC", "big-model", BigDecimal.ONE, BigDecimal.ONE)));
    }

    @Test
    void savesOnlyTheHashOfTheKey() {
        when(registrations.addApp(any(), eq("job-app"), any())).thenReturn(true);

        String key = service.register(ADMIN, "job-app", BigDecimal.ONE);

        ArgumentCaptor<String> saved = ArgumentCaptor.forClass(String.class);
        verify(registrations).addKey(any(), saved.capture());
        assertThat(key).startsWith("nx_").hasSizeGreaterThan(40);
        assertThat(saved.getValue()).isEqualTo(ApiKeyService.sha256(key)).isNotEqualTo(key);
    }

    @Test
    void refusesANameThatIsTakenOrStrange() {
        assertThatThrownBy(() -> service.register(ADMIN, "job-app", BigDecimal.ONE))
                .hasMessage("There is an app with this name already");
        assertThatThrownBy(() -> service.register(ADMIN, "Job App!", BigDecimal.ONE))
                .hasMessageContaining("small letters");
        verifyNoInteractions(auditEvents);
    }

    @Test
    void aNewKeySwitchesTheOldOneOffAndIsNotInTheAuditLog() {
        String key = service.replaceKey(ADMIN, "job-app");

        verify(registrations).switchOffKeys(appId);
        verify(registrations).addKey(appId, ApiKeyService.sha256(key));
        verify(auditEvents).save(ADMIN, "KEY_REPLACED", "job-app", "application key", "old key", "new key");
    }

    @Test
    void refusesAModelWithoutAPrice() {
        assertThatThrownBy(() -> service.addAiJob(ADMIN, "job-app", job("jobs.cover_letter", "unknown-model")))
                .hasMessage("Please choose a model from the list");
        assertThatThrownBy(() -> service.addAiJob(ADMIN, "job-app", job("letter", "big-model")))
                .hasMessageContaining("two parts with a dot");
        verify(registrations, never()).addUseCase(any(), any(), any());
    }

    private NewAiJob job(String name, String model) {
        return new NewAiJob(name, "", null, "Write a letter for {{job}}", "ANTHROPIC", model, 1000, null, null);
    }
}
