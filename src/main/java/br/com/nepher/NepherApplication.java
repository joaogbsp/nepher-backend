package br.com.nepher;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Ponto de entrada do backend NEPHER.
 *
 * <p>Cada subpacote direto de {@code br.com.nepher} é um módulo de aplicação do Spring Modulith
 * (ADR-001). As fronteiras são verificadas em {@code ModularityTests}.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class NepherApplication {

    public static void main(String[] args) {
        SpringApplication.run(NepherApplication.class, args);
    }
}
