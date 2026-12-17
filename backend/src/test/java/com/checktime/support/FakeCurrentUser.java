package com.checktime.support;

import com.checktime.auth.CurrentUser;

import java.util.UUID;

/** Usuario con la sesion iniciada en los tests; se puede cambiar en cada test. */
public class FakeCurrentUser implements CurrentUser {

    private String uid;
    private String email;

    public FakeCurrentUser() {
        reset();
    }

    /** Un usuario nuevo, distinto en cada test. */
    public void reset() {
        signInAs("user-" + UUID.randomUUID(), "empleado@checktime.test");
    }

    public void signInAs(String uid, String email) {
        this.uid = uid;
        this.email = email;
    }

    @Override public String uid() { return uid; }
    @Override public String email() { return email; }
}
