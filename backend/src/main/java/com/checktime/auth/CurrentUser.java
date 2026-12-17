package com.checktime.auth;

/** Usuario que ha iniciado sesion en la peticion actual. */
public interface CurrentUser {

    /** Identificador de Firebase Authentication. */
    String uid();

    String email();
}
