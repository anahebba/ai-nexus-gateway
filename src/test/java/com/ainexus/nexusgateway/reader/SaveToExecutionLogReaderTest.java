package com.ainexus.nexusgateway.reader;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.dto.AiCallEvent;
import com.ainexus.nexusgateway.entity.ExecutionLog;
import com.ainexus.nexusgateway.repository.ExecutionLogRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataAccessResourceFailureException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Tests turning one Kafka message into one row. */
class SaveToExecutionLogReaderTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private final ExecutionLogRepository executionLogs = mock(ExecutionLogRepository.class);
    private final SaveToExecutionLogReader reader = new SaveToExecutionLogReader(executionLogs, json);
    private final ExecutionLog call = new ExecutionLog(UUID.randomUUID(), "insights.country_pay");

    @Test
    void savesTheSameValuesThatWereSent() {
        call.setup(1, "FAKE", "fake-model");
        call.success(126, 324, new BigDecimal("0.000175"), 2376);

        reader.saveOneCall(json.writeValueAsString(AiCallEvent.from(call)));

        ArgumentCaptor<ExecutionLog> saved = ArgumentCaptor.forClass(ExecutionLog.class);
        verify(executionLogs).save(saved.capture());
        assertThat(saved.getValue()).usingRecursiveComparison().isEqualTo(call);
    }

    @Test
    void reportsTheErrorWhenPostgresIsDownSoTheEventComesAgain() {
        when(executionLogs.save(any())).thenThrow(new DataAccessResourceFailureException("down"));
        String message = json.writeValueAsString(AiCallEvent.from(call));

        assertThatThrownBy(() -> reader.saveOneCall(message))
                .isInstanceOf(DataAccessResourceFailureException.class);
    }

    @Test
    void refusesAMessageThatIsNotJson() {
        assertThatThrownBy(() -> reader.saveOneCall("hello")).isInstanceOf(JacksonException.class);
        verifyNoInteractions(executionLogs);
    }

    @Test
    void refusesAnEventWithoutAnId() {
        assertThatThrownBy(() -> reader.saveOneCall("{}")).hasMessage("The event has no id or no time");
        verifyNoInteractions(executionLogs);
    }
}
