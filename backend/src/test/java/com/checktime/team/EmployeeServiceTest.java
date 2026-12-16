package com.checktime.team;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class EmployeeServiceTest {

    @Autowired EmployeeRepository repository;
    @Autowired EmployeeService service;

    @Test
    void createsAnEmptyProfileTheFirstTimeAndOnlyOnce() {
        EmployeeView me = service.me();
        assertThat(me.firstName()).isEmpty();
        assertThat(me.photoUrl()).isNull();
        assertThat(service.me().id()).isEqualTo(me.id());
    }

    @Test
    void updatesProfileTrimmingAndValidating() {
        EmployeeView me = service.updateMe("  Miguel ", " Pérez López ", " Desarrollador ");
        assertThat(me.firstName()).isEqualTo("Miguel");
        assertThat(me.lastName()).isEqualTo("Pérez López");
        assertThat(me.jobTitle()).isEqualTo("Desarrollador");

        assertThatThrownBy(() -> service.updateMe(" ", "Pérez", "Dev"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("nombre");
        assertThatThrownBy(() -> service.updateMe("Miguel", "", "Dev"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("apellidos");
        assertThatThrownBy(() -> service.updateMe("x".repeat(101), "Pérez", "Dev"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("100");
        // El puesto es opcional
        assertThat(service.updateMe("Miguel", "Pérez", "").jobTitle()).isEmpty();
    }

    @Test
    void photoUploadValidatesAndVersionsTheUrl() {
        EmployeeView first = service.setMyPhoto(new byte[]{1, 2, 3}, "image/png");
        assertThat(first.photoUrl()).startsWith("/api/employees/" + first.id() + "/photo?v=");
        EmployeeView second = service.setMyPhoto(new byte[]{4, 5}, "image/jpeg");
        assertThat(second.photoUrl()).isNotEqualTo(first.photoUrl());
        assertThat(service.withPhoto(first.id())).hasValueSatisfying(e ->
                assertThat(e.getPhotoContentType()).isEqualTo("image/jpeg"));

        assertThatThrownBy(() -> service.setMyPhoto(new byte[]{1}, "application/pdf"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("JPG");
        assertThatThrownBy(() -> service.setMyPhoto(new byte[EmployeeService.MAX_PHOTO_BYTES + 1], "image/png"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("2 MB");

        assertThat(service.removeMyPhoto().photoUrl()).isNull();
        assertThat(service.withPhoto(first.id())).isEmpty();
    }

    @Test
    void colleaguesExcludeMeAndAreSortedByName() {
        service.me();
        repository.saveAll(List.of(
                new Employee("Pablo", "Ortega", "Frontend", false),
                new Employee("Ana", "Ruiz", "Backend", false)));
        assertThat(service.colleagues()).extracting(EmployeeView::firstName).containsExactly("Ana", "Pablo");
    }
}
