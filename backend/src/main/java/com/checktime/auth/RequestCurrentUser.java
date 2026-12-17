package com.checktime.auth;

import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/** Lee el usuario que {@link FirebaseAuthFilter} ha dejado en la peticion. */
@Component
class RequestCurrentUser implements CurrentUser {

    @Override
    public String uid() {
        return user().uid();
    }

    @Override
    public String email() {
        return user().email();
    }

    private static AuthenticatedUser user() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        Object user = attrs == null ? null
                : attrs.getAttribute(FirebaseAuthFilter.USER_ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
        if (user instanceof AuthenticatedUser u) return u;
        throw new IllegalStateException("No hay ningun usuario con la sesion iniciada");
    }
}
