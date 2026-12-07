package br.com.nepher.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

class AuditRecorderJsonTest {

    @Test
    void writesSortedEscapedJson() {
        String json = AuditRecorder.toJson(Map.of("to", "APROVADO", "from", "PENDENTE \"x\"\n"));

        assertThat(json).isEqualTo("{\"from\":\"PENDENTE \\\"x\\\"\\n\",\"to\":\"APROVADO\"}");
    }
}
