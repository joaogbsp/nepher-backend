package br.com.nepher.tenant.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import br.com.nepher.shared.NepherException;

class CategoryTest {

    @Test
    void slugRemovesAccentsAndPunctuation() {
        assertThat(Category.slugOf("Salão de Beleza")).isEqualTo("salao-de-beleza");
        assertThat(Category.slugOf("  Estética & Bem-estar! ")).isEqualTo("estetica-bem-estar");
        assertThat(Category.slugOf("Barbearia")).isEqualTo("barbearia");
    }

    @Test
    void rejectsNamesWithoutLettersOrDigits() {
        assertThatThrownBy(() -> Category.slugOf("!!!")).isInstanceOf(NepherException.BusinessRuleViolation.class);
    }
}
