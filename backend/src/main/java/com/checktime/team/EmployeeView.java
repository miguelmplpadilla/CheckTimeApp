package com.checktime.team;

/**
 * @param photoUrl URL de la foto (con la version para evitar caches viejas), o null si no tiene
 */
public record EmployeeView(String id, String firstName, String lastName, String jobTitle, String photoUrl) {

    static EmployeeView of(Employee e) {
        String photoUrl = e.hasPhoto() ? "/api/employees/" + e.getId() + "/photo?v=" + e.getPhotoVersion() : null;
        return new EmployeeView(e.getId(), e.getFirstName(), e.getLastName(), e.getJobTitle(), photoUrl);
    }
}
