package com.checktime.auth;

/** Datos del token de Firebase ya verificado. */
public record AuthenticatedUser(String uid, String email) {
}
