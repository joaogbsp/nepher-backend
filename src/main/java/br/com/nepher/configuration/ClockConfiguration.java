package br.com.nepher.configuration;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Relógio único da aplicação, sempre em UTC (RNF10). Serviços recebem {@link Clock} por injeção
 * para que regras de tempo (antecedência, expiração, janelas) sejam testáveis.
 */
@Configuration(proxyBeanMethods = false)
class ClockConfiguration {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
