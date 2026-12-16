package com.checktime.notification;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Carga notificaciones de ejemplo si la tabla esta vacia, para ver el panel mientras no exista
 * una forma de crearlas. Se desactiva con {@code checktime.demo-data=false}.
 */
@Configuration
@ConditionalOnProperty(name = "checktime.demo-data", havingValue = "true")
class DemoNotifications {

    @Bean
    ApplicationRunner seedNotifications(NotificationRepository repository, Clock clock) {
        return args -> {
            if (repository.count() > 0) return;
            Instant now = clock.instant();
            repository.saveAll(List.of(
                    new Notification(NotificationType.EVENT, "Reunión de equipo",
                            "Revisión semanal de objetivos en la sala 2.", now.plus(Duration.ofHours(3))),
                    new Notification(NotificationType.EVENT, "Formación en prevención de riesgos",
                            "Sesión obligatoria online.", now.plus(Duration.ofDays(2))),
                    new Notification(NotificationType.EVENT, "Festivo",
                            "Oficina cerrada.", now.plus(Duration.ofDays(14))),
                    new Notification(NotificationType.NOTICE, "Recuerda fichar tus pausas",
                            "Pulsa pausa al salir a comer y play al volver.", now.minus(Duration.ofHours(2))),
                    new Notification(NotificationType.NOTICE, "Calendario de vacaciones",
                            "Ya puedes solicitar las vacaciones de verano.", now.minus(Duration.ofDays(1)))));
        };
    }
}
