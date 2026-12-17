package com.checktime.auth;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Exige un token de Firebase Authentication valido ({@code Authorization: Bearer <idToken>}) en todas las
 * llamadas a {@code /api}. Solo se admite el inicio de sesion con correo y contraseña.
 */
@Component
class FirebaseAuthFilter extends OncePerRequestFilter {

    static final String USER_ATTRIBUTE = AuthenticatedUser.class.getName();

    private static final Logger log = LoggerFactory.getLogger(FirebaseAuthFilter.class);
    private static final String BEARER = "Bearer ";
    private static final String PASSWORD_PROVIDER = "password";
    /** Las fotos se cargan con {@code <img src>}, que no puede enviar la cabecera; la URL no revela nada mas. */
    private static final Pattern PUBLIC_PHOTO = Pattern.compile("^/api/employees/[^/]+/photo$");

    private final FirebaseAuth auth;

    FirebaseAuthFilter(FirebaseAuth auth) {
        this.auth = auth;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (!path.startsWith("/api/")) return true;
        if ("OPTIONS".equals(request.getMethod())) return true;
        return "GET".equals(request.getMethod()) && PUBLIC_PHOTO.matcher(path).matches();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER)) {
            unauthorized(response, "Inicia sesión para continuar");
            return;
        }
        FirebaseToken token;
        try {
            token = auth.verifyIdToken(header.substring(BEARER.length()).strip());
        } catch (FirebaseAuthException | IllegalArgumentException e) {
            log.debug("Token rechazado: {}", e.getMessage());
            unauthorized(response, "La sesión no es válida o ha caducado");
            return;
        }
        if (!PASSWORD_PROVIDER.equals(signInProvider(token)) || token.getEmail() == null) {
            unauthorized(response, "Solo se puede iniciar sesión con correo electrónico");
            return;
        }
        request.setAttribute(USER_ATTRIBUTE, new AuthenticatedUser(token.getUid(), token.getEmail()));
        chain.doFilter(request, response);
    }

    private static Object signInProvider(FirebaseToken token) {
        return token.getClaims().get("firebase") instanceof Map<?, ?> firebase ? firebase.get("sign_in_provider") : null;
    }

    private static void unauthorized(HttpServletResponse response, String detail) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"status\":401,\"title\":\"Unauthorized\",\"detail\":\"" + detail + "\"}");
    }
}
