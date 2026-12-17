package com.checktime.company;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.SetOptions;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;

import static com.checktime.firebase.FirestoreSupport.await;

/** Ajustes de la empresa, en el documento {@code settings/company} (de momento hay una sola empresa). */
@Repository
public class CompanySettingsRepository {

    private final Firestore db;

    public CompanySettingsRepository(Firestore db) {
        this.db = db;
    }

    /** Municipio (codigo INE) donde esta la empresa; determina los festivos autonomicos y locales. */
    public Optional<String> municipalityCode() {
        return Optional.ofNullable(await(document().get()).getString("municipalityCode"));
    }

    public void saveMunicipalityCode(String code) {
        await(document().set(Map.of("municipalityCode", code), SetOptions.merge()));
    }

    private DocumentReference document() {
        return db.collection("settings").document("company");
    }
}
