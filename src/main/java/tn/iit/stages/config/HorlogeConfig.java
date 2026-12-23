package tn.iit.stages.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Horloge unique de l'application : l'heure est celle de Tunis, et les tests peuvent la fixer. */
@Configuration
public class HorlogeConfig {

    @Bean
    public Clock horloge() {
        return Clock.system(ZoneId.of("Africa/Tunis"));
    }
}
