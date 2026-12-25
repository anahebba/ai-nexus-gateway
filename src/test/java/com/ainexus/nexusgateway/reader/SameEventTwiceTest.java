package com.ainexus.nexusgateway.reader;

import static org.assertj.core.api.Assertions.assertThat;

import com.ainexus.nexusgateway.dto.AiCallEvent;
import com.ainexus.nexusgateway.entity.ExecutionLog;
import com.ainexus.nexusgateway.repository.ExecutionLogRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Uses the real database. @Transactional removes the test row afterwards. */
@SpringBootTest
@Transactional
class SameEventTwiceTest {

    @Autowired private ExecutionLogRepository executionLogs;
    @Autowired private JsonMapper json;

    @Test
    void theSameEventTwiceGivesOneRow() {
        ExecutionLog call = new ExecutionLog(UUID.randomUUID(), "insights.country_pay");
        call.success(126, 324, new BigDecimal("0.000175"), 2376);
        String message = json.writeValueAsString(AiCallEvent.from(call));
        SaveToExecutionLogReader reader = new SaveToExecutionLogReader(executionLogs, json);
        long rowsBefore = executionLogs.count();

        reader.saveOneCall(message);
        executionLogs.flush();
        reader.saveOneCall(message);
        executionLogs.flush();

        assertThat(executionLogs.count()).isEqualTo(rowsBefore + 1);
    }
}
