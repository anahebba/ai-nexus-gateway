package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.entity.PromptVersion;
import com.ainexus.nexusgateway.entity.UseCaseConfig;
import com.ainexus.nexusgateway.repository.AuditEventRepository;
import com.ainexus.nexusgateway.repository.UseCaseConfigRepository;
import com.ainexus.nexusgateway.repository.UseCaseConfigRepository.SetupIds;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Tests who may switch a prompt version, and that Postgres changes before Redis is cleared. */
class PromptVersionAdminServiceTest {

    private final UseCaseConfigRepository configs = mock(UseCaseConfigRepository.class);
    private final AuditEventRepository auditEvents = mock(AuditEventRepository.class);
    private final UseCaseSetupService useCaseSetups = mock(UseCaseSetupService.class);
    private final PlatformTransactionManager database = mock(PlatformTransactionManager.class);

    @Test
    void changesPostgresFirstAndClearsRedisAfterTheSave() {
        UUID configId = UUID.randomUUID();
        UUID useCaseId = UUID.randomUUID();
        UUID appId = UUID.randomUUID();
        SetupIds setupIds = mock(SetupIds.class);
        when(setupIds.getConfigId()).thenReturn(configId);
        when(setupIds.getUseCaseId()).thenReturn(useCaseId);
        when(setupIds.getApplicationId()).thenReturn(appId);
        when(configs.findIdsForPromptVersion("salary-app", "greet", 3)).thenReturn(Optional.of(setupIds));
        PromptVersion oldPrompt = mock(PromptVersion.class);
        when(oldPrompt.getVersion()).thenReturn(1);
        UseCaseConfig oldSetup = mock(UseCaseConfig.class);
        when(oldSetup.getPromptVersion()).thenReturn(oldPrompt);
        when(configs.findActive(appId, "greet")).thenReturn(Optional.of(oldSetup));

        service("secret").activatePromptVersion("secret", "salary-app", "greet", 3);

        // The order matters: both updates and the audit record, then the save, and only then Redis
        InOrder order = inOrder(configs, auditEvents, database, useCaseSetups);
        order.verify(configs).switchOffAllSetups(useCaseId);
        order.verify(configs).switchOnSetup(configId);
        order.verify(auditEvents).save(null, "PROMPT_VERSION_SWITCHED", "salary-app", "greet", "1", "3");
        order.verify(database).commit(null);
        order.verify(useCaseSetups).removeFromRedis(appId, "greet");
    }

    @Test
    void undoesTheSwitchWhenTheAuditRecordCannotBeSaved() {
        when(configs.findIdsForPromptVersion("salary-app", "greet", 3))
                .thenReturn(Optional.of(mock(SetupIds.class)));
        doThrow(new IllegalStateException("audit failed"))
                .when(auditEvents).save(any(), anyString(), anyString(), anyString(), any(), anyString());

        assertThatThrownBy(() -> service("secret").activatePromptVersion("secret", "salary-app", "greet", 3))
                .hasMessage("audit failed");

        verify(database).rollback(any());
        verifyNoInteractions(useCaseSetups);
    }

    @Test
    void refusesAWrongAdminKey() {
        assertThatThrownBy(() -> service("secret").activatePromptVersion("guess", "salary-app", "greet", 3))
                .hasMessage("Admin key is not valid");
        verifyNoInteractions(configs, useCaseSetups);
    }

    @Test
    void refusesEveryoneWhenNoAdminKeyIsSet() {
        assertThatThrownBy(() -> service("").activatePromptVersion("", "salary-app", "greet", 3))
                .hasMessage("Admin key is not valid");
    }

    @Test
    void saysWhenTheVersionDoesNotExist() {
        when(configs.findIdsForPromptVersion("salary-app", "greet", 99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service("secret").activatePromptVersion("secret", "salary-app", "greet", 99))
                .hasMessageContaining("version 99");
        verifyNoInteractions(useCaseSetups);
    }

    private PromptVersionAdminService service(String adminKey) {
        return new PromptVersionAdminService(adminKey, configs, auditEvents, useCaseSetups,
                new TransactionTemplate(database));
    }
}
