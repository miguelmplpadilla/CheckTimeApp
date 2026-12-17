package com.checktime.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Comprueba el filtro de inicio de sesion. Con el emulador de Auth, el Admin SDK acepta tokens sin firmar pero
 * sigue comprobando el proyecto, el emisor y la caducidad, asi que aqui se fabrican los tokens que daria el emulador.
 */
@SpringBootTest
@AutoConfigureMockMvc
class FirebaseAuthFilterTest {

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    @Autowired
    MockMvc mvc;

    @Value("${checktime.firebase.firestore-emulator-host}")
    String firestoreHost;
    @Value("${checktime.firebase.auth-emulator-host}")
    String authHost;
    @Value("${checktime.firebase.project-id}")
    String projectId;

    /** Vacia los emuladores y crea las cuentas (en el emulador el Admin SDK comprueba que existan). */
    @BeforeEach
    void prepareEmulators() throws Exception {
        send(HttpRequest.newBuilder(URI.create("http://" + firestoreHost + "/emulator/v1/projects/" + projectId
                + "/databases/(default)/documents")).DELETE());
        send(HttpRequest.newBuilder(URI.create("http://" + authHost + "/emulator/v1/projects/" + projectId
                + "/accounts")).DELETE());
        createAccount("{\"localId\":\"ana-uid\",\"email\":\"ana@checktime.test\",\"password\":\"secreto123\"}");
        createAccount("{\"localId\":\"anon-uid\"}");
        createAccount("{\"localId\":\"google-uid\",\"email\":\"ana@gmail.test\"}");
    }

    private void createAccount(String json) throws Exception {
        send(HttpRequest.newBuilder(URI.create("http://" + authHost + "/identitytoolkit.googleapis.com/v1/projects/"
                        + projectId + "/accounts"))
                .header("Authorization", "Bearer owner")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)));
    }

    private static void send(HttpRequest.Builder request) throws Exception {
        HttpResponse<String> response = HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException("El emulador respondio " + response.statusCode() + ": " + response.body());
        }
    }

    @Test
    void rejectsRequestsWithoutAValidToken() throws Exception {
        mvc.perform(get("/api/clock")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/clock").header("Authorization", "Bearer no-es-un-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("La sesión no es válida o ha caducado"));
    }

    @Test
    void emailAndPasswordUsersCanUseTheApiAsThemselves() throws Exception {
        String token = token(projectId, "ana-uid", "ana@checktime.test", "password", 3600);
        mvc.perform(get("/api/clock").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("IDLE"));
        mvc.perform(get("/api/team/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value(""));
    }

    @Test
    void otherSignInMethodsAreRejected() throws Exception {
        String anonymous = token(projectId, "anon-uid", null, "anonymous", 3600);
        mvc.perform(get("/api/clock").header("Authorization", "Bearer " + anonymous))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Solo se puede iniciar sesión con correo electrónico"));
        String google = token(projectId, "google-uid", "ana@gmail.test", "google.com", 3600);
        mvc.perform(get("/api/clock").header("Authorization", "Bearer " + google))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokensAndTokensOfOtherProjectsAreRejected() throws Exception {
        String expired = token(projectId, "ana-uid", "ana@checktime.test", "password", -600); // el SDK tolera 5 min de desfase
        mvc.perform(get("/api/clock").header("Authorization", "Bearer " + expired)).andExpect(status().isUnauthorized());
        String otherProject = token("otro-proyecto", "ana-uid", "ana@checktime.test", "password", 3600);
        mvc.perform(get("/api/clock").header("Authorization", "Bearer " + otherProject)).andExpect(status().isUnauthorized());
    }

    @Test
    void photosAreServedWithoutTokenBecauseImgTagsCannotSendIt() throws Exception {
        mvc.perform(get("/api/employees/alguien/photo")).andExpect(status().isNotFound());
    }

    /** Token como los del emulador de Auth (sin firma), que caduca dentro de {@code expiresInSeconds}. */
    private static String token(String project, String uid, String email, String provider, long expiresInSeconds) {
        long now = Instant.now().getEpochSecond();
        String emailClaim = email == null ? "" : "\"email\":\"" + email + "\",";
        String payload = "{" + emailClaim
                + "\"firebase\":{\"sign_in_provider\":\"" + provider + "\"},"
                + "\"iat\":" + now + ",\"auth_time\":" + now + ",\"exp\":" + (now + expiresInSeconds) + ","
                + "\"aud\":\"" + project + "\",\"iss\":\"https://securetoken.google.com/" + project + "\","
                + "\"sub\":\"" + uid + "\",\"user_id\":\"" + uid + "\"}";
        return base64("{\"alg\":\"none\",\"typ\":\"JWT\"}") + "." + base64(payload) + ".";
    }

    private static String base64(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
