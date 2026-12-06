package br.com.mediclinic.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Expõe o relógio como bean. Os serviços recebem o Clock por injeção, o que
 * permite fixar "agora" nos testes (nada de depender da hora real da máquina).
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
