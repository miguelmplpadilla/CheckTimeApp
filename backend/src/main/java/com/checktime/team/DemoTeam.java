package com.checktime.team;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import java.util.List;

/**
 * Compañeros de ejemplo, si aun no hay ninguno, para ver la pantalla de Equipo.
 * Se desactiva con {@code checktime.demo-data=false}.
 */
@Configuration
@ConditionalOnProperty(name = "checktime.demo-data", havingValue = "true")
class DemoTeam {

    @Bean
    @Order(1)
    ApplicationRunner seedTeam(EmployeeRepository repository) {
        return args -> {
            if (repository.existsByCurrentUserFalse()) return;
            repository.saveAll(List.of(
                    new Employee("Lucía", "Ferrer Soler", "Responsable de equipo", false),
                    new Employee("Javier", "Moreno Gil", "Desarrollador backend", false),
                    new Employee("Marta", "Navarro Ruiz", "Diseñadora UX/UI", false),
                    new Employee("Pablo", "Ortega Sanz", "Desarrollador frontend", false),
                    new Employee("Carmen", "Vidal Pons", "Técnica de Recursos Humanos", false),
                    new Employee("Sergio", "Blasco Martí", "Administrador de sistemas", false)));
        };
    }
}
