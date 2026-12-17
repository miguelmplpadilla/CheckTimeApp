package com.checktime.team;

import com.google.api.gax.rpc.AlreadyExistsException;
import com.google.cloud.firestore.Blob;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.checktime.firebase.FirestoreSupport.await;

/**
 * Empleados en {@code employees/{id}} y sus fotos en {@code employeePhotos/{id}} (aparte, porque un documento
 * de Firestore no puede pasar de 1 MiB y asi la lista del equipo no descarga las imagenes).
 */
@Repository
public class EmployeeRepository {

    private static final String EMPLOYEES = "employees";
    private static final String PHOTOS = "employeePhotos";

    private final Firestore db;

    public EmployeeRepository(Firestore db) {
        this.db = db;
    }

    public Optional<Employee> findById(String id) {
        DocumentSnapshot doc = await(db.collection(EMPLOYEES).document(id).get());
        return doc.exists() ? Optional.of(fromDocument(doc)) : Optional.empty();
    }

    public List<Employee> findAll() {
        return await(db.collection(EMPLOYEES).get()).getDocuments().stream().map(EmployeeRepository::fromDocument).toList();
    }

    public Employee save(Employee e) {
        await(db.collection(EMPLOYEES).document(e.getId()).set(toDocument(e)));
        return e;
    }

    /** Crea el empleado solo si no existe. Devuelve false si ya existia. */
    public boolean createIfAbsent(Employee e) {
        try {
            await(db.collection(EMPLOYEES).document(e.getId()).create(toDocument(e)));
            return true;
        } catch (AlreadyExistsException ex) {
            return false;
        }
    }

    public Optional<EmployeePhoto> findPhoto(String id) {
        DocumentSnapshot doc = await(db.collection(PHOTOS).document(id).get());
        if (!doc.exists() || doc.getBlob("data") == null) return Optional.empty();
        return Optional.of(new EmployeePhoto(doc.getBlob("data").toBytes(), doc.getString("contentType")));
    }

    /** Guarda la foto y la ficha del empleado (con la version nueva) a la vez. */
    public void savePhoto(Employee e, byte[] bytes) {
        Map<String, Object> photo = Map.of("data", Blob.fromBytes(bytes), "contentType", e.getPhotoContentType());
        await(db.batch()
                .set(db.collection(PHOTOS).document(e.getId()), photo)
                .set(db.collection(EMPLOYEES).document(e.getId()), toDocument(e))
                .commit());
    }

    public void deletePhoto(Employee e) {
        await(db.batch()
                .delete(db.collection(PHOTOS).document(e.getId()))
                .set(db.collection(EMPLOYEES).document(e.getId()), toDocument(e))
                .commit());
    }

    private static Map<String, Object> toDocument(Employee e) {
        Map<String, Object> doc = new HashMap<>();
        doc.put("email", e.getEmail());
        doc.put("firstName", e.getFirstName());
        doc.put("lastName", e.getLastName());
        doc.put("jobTitle", e.getJobTitle());
        doc.put("photoContentType", e.getPhotoContentType());
        doc.put("photoVersion", e.getPhotoVersion());
        return doc;
    }

    private static Employee fromDocument(DocumentSnapshot doc) {
        Long version = doc.getLong("photoVersion");
        return new Employee(doc.getId(), doc.getString("email"), text(doc, "firstName"), text(doc, "lastName"),
                text(doc, "jobTitle"), doc.getString("photoContentType"), version == null ? 0 : version.intValue());
    }

    private static String text(DocumentSnapshot doc, String field) {
        String v = doc.getString(field);
        return v == null ? "" : v;
    }
}
