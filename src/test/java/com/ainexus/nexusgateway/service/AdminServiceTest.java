package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.repository.UseCaseConfigRepository;
import com.ainexus.nexusgateway.repository.UseCaseConfigRepository.Ids;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class AdminServiceTest {

    private final UseCaseConfigRepository configs = mock(UseCaseConfigRepository.class);
    private final SetupService setups = mock(SetupService.class);
    private final PlatformTransactionManager database = mock(PlatformTransactionManager.class);

    @Test
    void changesPostgresFirstAndClearsRedisAfterTheSave() {
        UUID configId = UUID.randomUUID();
        UUID useCaseId = UUID.randomUUID();
        UUID appId = UUID.randomUUID();
        Ids ids = mock(Ids.class);
        when(ids.getConfigId()).thenReturn(configId);
        when(ids.getUseCaseId()).thenReturn(useCaseId);
        when(ids.getApplicationId()).thenReturn(appId);
        when(configs.findIds("salary-app", "greet", 3)).thenReturn(Optional.of(ids));

        service("secret").activate("secret", "salary-app", "greet", 3);

        InOrder order = inOrder(configs, database, setups);
        order.verify(configs).switchOff(useCaseId);
        order.verify(configs).switchOn(configId);
        order.verify(database).commit(null);
        order.verify(setups).forget(appId, "greet");
    }

    @Test
    void refusesAWrongAdminKey() {
        assertThatThrownBy(() -> service("secret").activate("guess", "salary-app", "greet", 3))
                .hasMessage("Admin key is not valid");
        verifyNoInteractions(configs, setups);
    }

    @Test
    void refusesEveryoneWhenNoAdminKeyIsSet() {
        assertThatThrownBy(() -> service("").activate("", "salary-app", "greet", 3))
                .hasMessage("Admin key is not valid");
    }

    @Test
    void saysWhenTheVersionDoesNotExist() {
        when(configs.findIds("salary-app", "greet", 99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service("secret").activate("secret", "salary-app", "greet", 99))
                .hasMessageContaining("version 99");
        verifyNoInteractions(setups);
    }

    private AdminService service(String adminKey) {
        return new AdminService(adminKey, configs, setups, new TransactionTemplate(database));
    }
}