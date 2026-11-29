package br.com.nepher.shared;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CorrelationIdTest {

    @Test
    void keepsWellFormedIncomingValue() {
        assertThat(CorrelationId.acceptOrGenerate("abc-12345")).isEqualTo("abc-12345");
    }

    @Test
    void replacesValuesThatCouldInjectIntoLogs() {
        assertThat(CorrelationId.acceptOrGenerate("abc\nFAKE LOG LINE")).isNotEqualTo("abc\nFAKE LOG LINE")
                .matches("[0-9a-f-]{36}");
        assertThat(CorrelationId.acceptOrGenerate("short")).matches("[0-9a-f-]{36}");
        assertThat(CorrelationId.acceptOrGenerate(null)).matches("[0-9a-f-]{36}");
        assertThat(CorrelationId.acceptOrGenerate("x".repeat(65))).matches("[0-9a-f-]{36}");
    }
}
