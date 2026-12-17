package com.checktime.team;

/**
 * Empleado de la empresa. Los que pueden iniciar sesion tienen como id su uid de Firebase Authentication;
 * los compañeros de ejemplo tienen un id fijo que empieza por {@code demo-}.
 */
public class Employee {

    private final String id;
    private String email;
    private String firstName;
    private String lastName;
    private String jobTitle;
    /** Tipo de la foto (la imagen se guarda aparte, en {@code employeePhotos}), o null si no tiene. */
    private String photoContentType;
    /** Cambia con cada foto nueva, para que el navegador no muestre una antigua de su cache. */
    private int photoVersion;

    public Employee(String id, String email, String firstName, String lastName, String jobTitle) {
        this(id, email, firstName, lastName, jobTitle, null, 0);
    }

    Employee(String id, String email, String firstName, String lastName, String jobTitle,
             String photoContentType, int photoVersion) {
        this.id = id;
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.jobTitle = jobTitle;
        this.photoContentType = photoContentType;
        this.photoVersion = photoVersion;
    }

    public void updateProfile(String firstName, String lastName, String jobTitle) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.jobTitle = jobTitle;
    }

    void updateEmail(String email) {
        this.email = email;
    }

    void photoChanged(String contentType) {
        this.photoContentType = contentType;
        this.photoVersion++;
    }

    public boolean hasPhoto() {
        return photoContentType != null;
    }

    public String fullName() {
        return (firstName + " " + lastName).strip();
    }

    public String getId() { return id; }
    public String getEmail() { return email; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getJobTitle() { return jobTitle; }
    public String getPhotoContentType() { return photoContentType; }
    public int getPhotoVersion() { return photoVersion; }
}
