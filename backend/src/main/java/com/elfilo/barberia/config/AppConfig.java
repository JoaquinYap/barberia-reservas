package com.elfilo.barberia.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AppConfig {

    /**
     * Reloj con la zona horaria del local. Los servicios lo reciben inyectado
     * en lugar de llamar a {@code LocalDate.now()}: así los tests pueden
     * reemplazarlo por un reloj fijo y probar casos como "hoy a las 18:00".
     */
    @Bean
    Clock clock(BarberiaProperties properties) {
        return Clock.system(properties.zonaHoraria());
    }

    /** Permite que el frontend (otro origen, por ejemplo localhost:3000) llame a la API. */
    @Bean
    WebMvcConfigurer cors(BarberiaProperties properties) {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**")
                        .allowedOrigins(properties.corsOrigenes().toArray(String[]::new))
                        .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE");
            }
        };
    }
}
