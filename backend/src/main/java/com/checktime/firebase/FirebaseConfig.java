package com.checktime.firebase;

import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.FirestoreOptions;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.cloud.FirestoreClient;
import com.google.firebase.internal.FirebaseProcessEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Conexion con Firebase: Firestore como base de datos y Firebase Authentication para el inicio de sesion.
 * <p>
 * En local se usan los emuladores de Firebase (ver {@code firebase.json}); en produccion, las credenciales
 * de una cuenta de servicio ({@code checktime.firebase.credentials-file} o {@code GOOGLE_APPLICATION_CREDENTIALS}).
 */
@Configuration
public class FirebaseConfig {

    private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);
    private static final String AUTH_EMULATOR_ENV = "FIREBASE_AUTH_EMULATOR_HOST";

    @Bean(destroyMethod = "delete")
    FirebaseApp firebaseApp(@Value("${checktime.firebase.project-id}") String projectId,
                            @Value("${checktime.firebase.credentials-file:}") String credentialsFile,
                            @Value("${checktime.firebase.firestore-emulator-host:}") String firestoreEmulator,
                            @Value("${checktime.firebase.auth-emulator-host:}") String authEmulator) throws IOException {
        boolean emulator = !firestoreEmulator.isBlank();
        if (!authEmulator.isBlank()) {
            // El Admin SDK solo lee el emulador de Auth de esta variable; asi tambien funciona desde el IDE.
            FirebaseProcessEnvironment.setenv(AUTH_EMULATOR_ENV, authEmulator);
        }

        FirestoreOptions.Builder firestore = FirestoreOptions.newBuilder().setProjectId(projectId);
        if (emulator) firestore.setEmulatorHost(firestoreEmulator);

        FirebaseOptions options = FirebaseOptions.builder()
                .setProjectId(projectId)
                .setCredentials(credentials(emulator, credentialsFile))
                .setFirestoreOptions(firestore.build())
                .build();

        log.info("Firebase: proyecto {}{}", projectId,
                emulator ? " (emuladores: Firestore " + firestoreEmulator + ", Auth " + authEmulator + ")" : "");
        // Cada contexto de Spring (por ejemplo en los tests) tiene su propia app con un nombre unico.
        return FirebaseApp.initializeApp(options, "checktime-" + System.identityHashCode(options));
    }

    @Bean
    Firestore firestore(FirebaseApp app) {
        return FirestoreClient.getFirestore(app);
    }

    @Bean
    FirebaseAuth firebaseAuth(FirebaseApp app) {
        return FirebaseAuth.getInstance(app);
    }

    private static GoogleCredentials credentials(boolean emulator, String credentialsFile) throws IOException {
        if (emulator) {
            // Los emuladores no comprueban las credenciales.
            return GoogleCredentials.create(new AccessToken("owner", null));
        }
        if (!credentialsFile.isBlank()) {
            try (InputStream in = new FileInputStream(credentialsFile)) {
                return GoogleCredentials.fromStream(in);
            }
        }
        return GoogleCredentials.getApplicationDefault();
    }
}
