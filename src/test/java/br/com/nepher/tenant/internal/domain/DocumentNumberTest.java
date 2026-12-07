package br.com.nepher.tenant.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import br.com.nepher.shared.NepherException;

class DocumentNumberTest {

    @Test
    void acceptsFormattedCpfAndCnpj() {
        assertThat(DocumentNumber.normalize("529.982.247-25")).isEqualTo("52998224725");
        assertThat(DocumentNumber.normalize("11.222.333/0001-81")).isEqualTo("11222333000181");
    }

    @Test
    void acceptsAlphanumericCnpjFromReceitaExample() {
        // Exemplo oficial da Receita Federal para o CNPJ alfanumérico (vigente desde julho de 2026).
        assertThat(DocumentNumber.normalize("12.ABC.345/01DE-35")).isEqualTo("12ABC34501DE35");
        assertThat(DocumentNumber.normalize("12.abc.345/01de-35")).isEqualTo("12ABC34501DE35");
    }

    @ParameterizedTest
    @ValueSource(strings = {"52998224724", "11111111111", "11222333000182", "12ABC34501DE36", "123", "",
            "1122233300018A", "12ABC34501DE3"})
    void rejectsInvalidDocuments(String document) {
        assertThatThrownBy(() -> DocumentNumber.normalize(document))
                .isInstanceOf(NepherException.BusinessRuleViolation.class)
                .extracting(e -> ((NepherException) e).code()).isEqualTo("INVALID_DOCUMENT");
    }

    @Test
    void rejectsNull() {
        assertThatThrownBy(() -> DocumentNumber.normalize(null)).isInstanceOf(NepherException.class);
    }
}
