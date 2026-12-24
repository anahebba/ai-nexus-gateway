package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.entity.ApiKey;
import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.repository.ApiKeyRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Tests that a key is checked by its hash, and that bad keys are refused. */
class ApiKeyServiceTest {

    // SHA-256 of "nx_demo_key", calculated outside our code
    private static final String HASH =
            "42e190391c1b4528fd838ef633b07b0b9077e1fc39d11c01715047a1601094dc";

    private final ApiKeyRepository repository = mock(ApiKeyRepository.class);
    private final ApiKeyService service = new ApiKeyService(repository);

    @Test
    void findsTheAppByTheHashOfItsKey() {
        Application app = mock(Application.class);
        ApiKey key = mock(ApiKey.class);
        when(key.getApplication()).thenReturn(app);
        when(repository.findActive(HASH)).thenReturn(Optional.of(key));

        assertThat(service.authenticate("nx_demo_key")).isSameAs(app);
    }

    @Test
    void rejectsAnUnknownKey() {
        when(repository.findActive(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.authenticate("wrong"))
                .isInstanceOf(NexusException.class)
                .hasMessage("API key is not valid");
    }

    @Test
    void rejectsAMissingKeyWithoutAskingTheDatabase() {
        assertThatThrownBy(() -> service.authenticate(null))
                .isInstanceOf(NexusException.class)
                .hasMessage("API key is missing");
        verifyNoInteractions(repository);
    }
}
