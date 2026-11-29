package com.agentgate.gateway.observability;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentgate.gateway.AgentCallIntegrationTest;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.micrometer.tracing.test.autoconfigure.AutoConfigureTracing;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/**
 * C4: every request gets a trace. Its traceId/spanId are put into the log context (MDC), so each log line
 * written while handling a call can be matched to the other lines of the same request.
 * (Spring Boot switches tracing off in tests unless @AutoConfigureTracing asks for it.)
 */
@AutoConfigureTracing
@ExtendWith(OutputCaptureExtension.class)
class TracingLogIntegrationTest extends AgentCallIntegrationTest {

    // Spring Boot's default correlation block in text logs: [<traceId>-<spanId>]
    private static final Pattern TRACE_AND_SPAN = Pattern.compile("\\[([0-9a-f]{16,32})-([0-9a-f]{16})]");

    @Test
    void callLogLineCarriesTraceIdAndSpanId(CapturedOutput output) {
        assertThat(call("support-bot", "1","getCustomer", "{\"id\": 1}")).hasStatusOk();

        String callLine = output.getOut().lines()
                .filter(line -> line.contains("call finished tool=getCustomer"))
                .reduce((first, last) -> last)
                .orElseThrow();
        assertThat(TRACE_AND_SPAN.matcher(callLine).find())
                .as("trace/span ids in: %s", callLine)
                .isTrue();
    }
}
