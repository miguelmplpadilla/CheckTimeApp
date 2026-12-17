package com.checktime.team;

import com.checktime.support.FirestoreTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmployeeServiceTest extends FirestoreTest {

    @Autowired EmployeeRepository repository;
    @Autowired EmployeeService service;

    @Test
    void createsAnEmptyProfileTheFirstTimeAndOnlyOnce() {
        EmployeeView me = service.me();
        assertThat(me.id()).isEqualTo(user.uid());
        assertThat(me.firstName()).isEmpty();
        assertThat(me.photoUrl()).isNull();
        assertThat(service.me().id()).isEqualTo(me.id());
        assertThat(repository.findAll()).hasSize(1);
        assertThat(repository.findById(user.uid())).hasValueSatisfying(e ->
                assertThat(e.getEmail()).isEqualTo("empleado@checktime.test"));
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
        assertThat(service.photo(first.id())).hasValueSatisfying(p -> {
            assertThat(p.contentType()).isEqualTo("image/jpeg");
            assertThat(p.bytes()).containsExactly(4, 5);
        });

        assertThatThrownBy(() -> service.setMyPhoto(new byte[]{1}, "application/pdf"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("JPG");
        assertThatThrownBy(() -> service.setMyPhoto(new byte[EmployeeService.MAX_PHOTO_BYTES + 1], "image/png"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("1 MB");

        assertThat(service.removeMyPhoto().photoUrl()).isNull();
        assertThat(service.photo(first.id())).isEmpty();
    }

    @Test
    void colleaguesExcludeMeAndAreSortedByName() {
        service.me();
        repository.save(new Employee("pablo", null, "Pablo", "Ortega", "Frontend"));
        repository.save(new Employee("ana", null, "Ana", "Ruiz", "Backend"));
        assertThat(service.colleagues()).extracting(EmployeeView::firstName).containsExactly("Ana", "Pablo");
    }
}
