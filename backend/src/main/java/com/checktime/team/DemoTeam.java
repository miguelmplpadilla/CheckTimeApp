package com.checktime.team;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import java.util.List;

/**
 * Compañeros de ejemplo, para ver la pantalla de Equipo. No pueden iniciar sesion.
 * Se desactiva con {@code checktime.demo-data=false}.
 */
@Configuration
@ConditionalOnProperty(name = "checktime.demo-data", havingValue = "true")
class DemoTeam {

    static final List<Employee> COLLEAGUES = List.of(
            new Employee("demo-lucia", null, "Lucía", "Ferrer Soler", "Responsable de equipo"),
            new Employee("demo-javier", null, "Javier", "Moreno Gil", "Desarrollador backend"),
            new Employee("demo-marta", null, "Marta", "Navarro Ruiz", "Diseñadora UX/UI"),
            new Employee("demo-pablo", null, "Pablo", "Ortega Sanz", "Desarrollador frontend"),
            new Employee("demo-carmen", null, "Carmen", "Vidal Pons", "Técnica de Recursos Humanos"),
            new Employee("demo-sergio", null, "Sergio", "Blasco Martí", "Administrador de sistemas"));

    @Bean
    @Order(1)
    ApplicationRunner seedTeam(EmployeeRepository repository) {
        return args -> COLLEAGUES.forEach(repository::createIfAbsent);
    }
}
