package com.checktime.team;

import com.checktime.auth.CurrentUser;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class EmployeeService {

    /** Un documento de Firestore no puede pasar de 1 MiB, y la foto se guarda en uno. */
    static final int MAX_PHOTO_BYTES = 1_000_000;
    static final int MAX_TEXT = 100;
    static final Set<String> PHOTO_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

    private final EmployeeRepository repository;
    private final CurrentUser user;

    public EmployeeService(EmployeeRepository repository, CurrentUser user) {
        this.repository = repository;
        this.user = user;
    }

    /** Perfil del usuario actual; se crea vacio la primera vez que inicia sesion. */
    public EmployeeView me() {
        return EmployeeView.of(currentEmployee());
    }

    public EmployeeView updateMe(String firstName, String lastName, String jobTitle) {
        Employee me = currentEmployee();
        me.updateProfile(clean(firstName, "El nombre", true), clean(lastName, "Los apellidos", true),
                clean(jobTitle, "El puesto", false));
        return EmployeeView.of(repository.save(me));
    }

    public EmployeeView setMyPhoto(byte[] bytes, String contentType) {
        if (bytes == null || bytes.length == 0) throw new IllegalArgumentException("La imagen está vacía");
        if (bytes.length > MAX_PHOTO_BYTES) throw new IllegalArgumentException("La imagen no puede superar 1 MB");
        if (contentType == null || !PHOTO_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("La imagen tiene que ser JPG, PNG, WebP o GIF");
        }
        Employee me = currentEmployee();
        me.photoChanged(contentType);
        repository.savePhoto(me, bytes);
        return EmployeeView.of(me);
    }

    public EmployeeView removeMyPhoto() {
        Employee me = currentEmployee();
        if (!me.hasPhoto()) return EmployeeView.of(me);
        me.photoChanged(null);
        repository.deletePhoto(me);
        return EmployeeView.of(me);
    }

    /** Compañeros: todos los empleados menos el usuario actual, por nombre. */
    public List<EmployeeView> colleagues() {
        String myId = user.uid();
        return repository.findAll().stream()
                .filter(e -> !e.getId().equals(myId))
                .sorted(BY_NAME)
                .map(EmployeeView::of)
                .toList();
    }

    /** Todos los empleados, por id. */
    public Map<String, Employee> allById() {
        return repository.findAll().stream().collect(Collectors.toMap(Employee::getId, e -> e));
    }

    public Optional<EmployeePhoto> photo(String id) {
        return repository.findPhoto(id);
    }

    /** Empleado que ha iniciado sesion; se crea con el perfil vacio si es la primera vez. */
    public Employee currentEmployee() {
        String uid = user.uid();
        Employee me = repository.findById(uid).orElseGet(() -> {
            Employee created = new Employee(uid, user.email(), "", "", "");
            // Si llegan varias peticiones a la vez en el primer inicio de sesion, solo una lo crea.
            return repository.createIfAbsent(created) ? created : repository.findById(uid).orElseThrow();
        });
        if (user.email() != null && !user.email().equals(me.getEmail())) {
            me.updateEmail(user.email());
            repository.save(me);
        }
        return me;
    }

    static final Comparator<Employee> BY_NAME = Comparator.comparing(Employee::getFirstName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(Employee::getLastName, String.CASE_INSENSITIVE_ORDER);

    private static String clean(String value, String field, boolean required) {
        String v = value == null ? "" : value.strip();
        if (required && v.isEmpty()) throw new IllegalArgumentException(field + " es obligatorio");
        if (v.length() > MAX_TEXT) throw new IllegalArgumentException(field + " no puede superar " + MAX_TEXT + " caracteres");
        return v;
    }
}
