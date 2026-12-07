package br.com.nepher.tenant.internal.domain;

import java.util.Locale;
import java.util.regex.Pattern;

import br.com.nepher.shared.NepherException;

/**
 * Validação de CPF e CNPJ, incluindo o CNPJ alfanumérico (IN RFB 2.229/2024, vigente desde julho de
 * 2026): 12 caracteres [0-9A-Z] + 2 dígitos verificadores, calculados com o valor ASCII − 48 de cada
 * caractere e os mesmos pesos do CNPJ numérico.
 */
public final class DocumentNumber {

    private static final Pattern CPF = Pattern.compile("^[0-9]{11}$");
    private static final Pattern CNPJ = Pattern.compile("^[0-9A-Z]{12}[0-9]{2}$");
    private static final Pattern FORMATTING = Pattern.compile("[.\\-/\\s]");
    private static final int[] CNPJ_WEIGHTS_1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] CNPJ_WEIGHTS_2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private DocumentNumber() {
    }

    /**
     * Remove pontuação, converte para maiúsculas e valida.
     *
     * @return documento normalizado (11 ou 14 caracteres)
     * @throws NepherException.BusinessRuleViolation se for inválido
     */
    public static String normalize(String raw) {
        if (raw == null) {
            throw invalid();
        }
        String value = FORMATTING.matcher(raw).replaceAll("").toUpperCase(Locale.ROOT);
        if (isValidCpf(value) || isValidCnpj(value)) {
            return value;
        }
        throw invalid();
    }

    public static boolean isCnpj(String normalized) {
        return normalized.length() == 14;
    }

    static boolean isValidCpf(String value) {
        if (!CPF.matcher(value).matches() || value.chars().distinct().count() == 1) {
            return false;
        }
        for (int length = 9; length <= 10; length++) {
            int sum = 0;
            for (int i = 0; i < length; i++) {
                sum += (value.charAt(i) - '0') * (length + 1 - i);
            }
            int digit = (sum * 10) % 11 % 10;
            if (digit != value.charAt(length) - '0') {
                return false;
            }
        }
        return true;
    }

    static boolean isValidCnpj(String value) {
        if (!CNPJ.matcher(value).matches() || value.chars().distinct().count() == 1) {
            return false;
        }
        int first = cnpjDigit(value, CNPJ_WEIGHTS_1);
        int second = cnpjDigit(value, CNPJ_WEIGHTS_2);
        return first == value.charAt(12) - '0' && second == value.charAt(13) - '0';
    }

    private static int cnpjDigit(String value, int[] weights) {
        int sum = 0;
        for (int i = 0; i < weights.length; i++) {
            sum += (value.charAt(i) - '0') * weights[i];
        }
        int remainder = sum % 11;
        return remainder < 2 ? 0 : 11 - remainder;
    }

    private static NepherException invalid() {
        return new NepherException.BusinessRuleViolation("INVALID_DOCUMENT", "CPF ou CNPJ inválido.");
    }
}
