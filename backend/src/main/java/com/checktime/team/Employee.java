package com.checktime.team;

import jakarta.persistence.*;

/** Empleado de la empresa. */
@Entity
@Table(name = "employee")
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String firstName = "";

    @Column(nullable = false, length = 100)
    private String lastName = "";

    @Column(nullable = false, length = 100)
    private String jobTitle = "";

    /**
     * Marca al empleado que usa la aplicacion. Provisional: cuando haya inicio de sesion,
     * el usuario actual saldra de la sesion.
     */
    @Column(name = "is_current_user", nullable = false)
    private boolean currentUser;

    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(length = EmployeeService.MAX_PHOTO_BYTES)
    private byte[] photo;

    @Column(length = 50)
    private String photoContentType;

    /** Cambia con cada foto nueva, para que el navegador no muestre una antigua de su cache. */
    @Column(nullable = false)
    private int photoVersion;

    protected Employee() {
    }

    public Employee(String firstName, String lastName, String jobTitle, boolean currentUser) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.jobTitle = jobTitle;
        this.currentUser = currentUser;
    }

    public void updateProfile(String firstName, String lastName, String jobTitle) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.jobTitle = jobTitle;
    }

    public void setPhoto(byte[] photo, String contentType) {
        this.photo = photo;
        this.photoContentType = contentType;
        this.photoVersion++;
    }

    public void removePhoto() {
        this.photo = null;
        this.photoContentType = null;
        this.photoVersion++;
    }

    public boolean hasPhoto() {
        return photoContentType != null;
    }

    public Long getId() { return id; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getJobTitle() { return jobTitle; }
    public boolean isCurrentUser() { return currentUser; }
    public byte[] getPhoto() { return photo; }
    public String getPhotoContentType() { return photoContentType; }
    public int getPhotoVersion() { return photoVersion; }
}
