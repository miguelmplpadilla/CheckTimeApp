package com.checktime.team;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional
public class EmployeeService {

    static final int MAX_PHOTO_BYTES = 2 * 1024 * 1024;
    static final int MAX_TEXT = 100;
    static final Set<String> PHOTO_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

    private final EmployeeRepository repository;

    public EmployeeService(EmployeeRepository repository) {
        this.repository = repository;
    }

    /** Perfil del usuario actual; se crea vacio la primera vez. */
    public EmployeeView me() {
        return EmployeeView.of(currentUser());
    }

    public EmployeeView updateMe(String firstName, String lastName, String jobTitle) {
        Employee me = currentUser();
        me.updateProfile(clean(firstName, "El nombre", true), clean(lastName, "Los apellidos", true),
                clean(jobTitle, "El puesto", false));
        return EmployeeView.of(me);
    }

    public EmployeeView setMyPhoto(byte[] bytes, String contentType) {
        if (bytes == null || bytes.length == 0) throw new IllegalArgumentException("La imagen está vacía");
        if (bytes.length > MAX_PHOTO_BYTES) throw new IllegalArgumentException("La imagen no puede superar 2 MB");
        if (contentType == null || !PHOTO_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("La imagen tiene que ser JPG, PNG, WebP o GIF");
        }
        Employee me = currentUser();
        me.setPhoto(bytes, contentType);
        return EmployeeView.of(me);
    }

    public EmployeeView removeMyPhoto() {
        Employee me = currentUser();
        me.removePhoto();
        return EmployeeView.of(me);
    }

    /** Compañeros: todos los empleados menos el usuario actual. */
    @Transactional(readOnly = true)
    public List<EmployeeView> colleagues() {
        return repository.findByCurrentUserFalseOrderByFirstNameAscLastNameAsc().stream().map(EmployeeView::of).toList();
    }

    @Transactional(readOnly = true)
    public Optional<Employee> withPhoto(long id) {
        return repository.findById(id).filter(Employee::hasPhoto);
    }

    /** Empleado que usa la aplicacion (provisional hasta que haya inicio de sesion). */
    public Employee currentEmployee() {
        return currentUser();
    }

    private Employee currentUser() {
        return repository.findFirstByCurrentUserTrue()
                .orElseGet(() -> repository.save(new Employee("", "", "", true)));
    }

    private static String clean(String value, String field, boolean required) {
        String v = value == null ? "" : value.strip();
        if (required && v.isEmpty()) throw new IllegalArgumentException(field + " es obligatorio");
        if (v.length() > MAX_TEXT) throw new IllegalArgumentException(field + " no puede superar " + MAX_TEXT + " caracteres");
        return v;
    }
}
