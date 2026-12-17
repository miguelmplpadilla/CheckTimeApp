package com.checktime.holiday;

import com.google.api.gax.rpc.AlreadyExistsException;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static com.checktime.firebase.FirestoreSupport.await;

/** Festivos locales en {@code localHolidays/{municipio}_{fecha}}. */
@Repository
public class LocalHolidayRepository {

    private static final String COLLECTION = "localHolidays";

    private final Firestore db;

    public LocalHolidayRepository(Firestore db) {
        this.db = db;
    }

    /** Festivos del municipio entre dos fechas (incluidas), por fecha. */
    public List<LocalHoliday> findByMunicipality(String municipalityCode, LocalDate from, LocalDate to) {
        return await(db.collection(COLLECTION).whereEqualTo("municipalityCode", municipalityCode).get())
                .getDocuments().stream()
                .map(LocalHolidayRepository::fromDocument)
                .filter(h -> !h.date().isBefore(from) && !h.date().isAfter(to))
                .sorted(Comparator.comparing(LocalHoliday::date))
                .toList();
    }

    /** Lo guarda si no habia ya un festivo ese dia en ese municipio. */
    public boolean createIfAbsent(LocalHoliday h) {
        try {
            await(db.collection(COLLECTION).document(h.id()).create(Map.of(
                    "municipalityCode", h.municipalityCode(), "date", h.date().toString(), "name", h.name())));
            return true;
        } catch (AlreadyExistsException e) {
            return false;
        }
    }

    public void deleteById(String id) {
        await(db.collection(COLLECTION).document(id).delete());
    }

    private static LocalHoliday fromDocument(DocumentSnapshot doc) {
        return new LocalHoliday(doc.getString("municipalityCode"), LocalDate.parse(doc.getString("date")),
                doc.getString("name"));
    }
}
