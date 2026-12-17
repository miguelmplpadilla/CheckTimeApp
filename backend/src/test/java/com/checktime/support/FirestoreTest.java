package com.checktime.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * Base de los tests que usan Firestore: van contra el emulador (proyecto {@code demo-checktime-test}),
 * que se vacia antes de cada test, y con un usuario con la sesion iniciada nuevo cada vez.
 */
@SpringBootTest
@Import(FirestoreTest.Config.class)
public abstract class FirestoreTest {

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    @Autowired
    protected FakeCurrentUser user;

    @Value("${checktime.firebase.firestore-emulator-host}")
    String emulatorHost;
    @Value("${checktime.firebase.project-id}")
    String projectId;

    @BeforeEach
    void cleanFirestore() throws IOException, InterruptedException {
        URI uri = URI.create("http://" + emulatorHost + "/emulator/v1/projects/" + projectId
                + "/databases/(default)/documents");
        HttpResponse<String> response;
        try {
            response = HTTP.send(HttpRequest.newBuilder(uri).DELETE().build(), HttpResponse.BodyHandlers.ofString());
        } catch (ConnectException e) {
            throw new IllegalStateException("El emulador de Firestore no esta arrancado en " + emulatorHost
                    + ". Lanza los tests con ./test.sh o arranca antes los emuladores de Firebase.", e);
        }
        if (response.statusCode() != 200) {
            throw new IllegalStateException("No se pudo vaciar el emulador de Firestore: " + response.body());
        }
        user.reset();
    }

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        FakeCurrentUser fakeCurrentUser() {
            return new FakeCurrentUser();
        }
    }
}
