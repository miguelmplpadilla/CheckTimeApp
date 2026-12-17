package com.checktime.clock;

import com.google.cloud.Timestamp;
import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import static com.checktime.firebase.FirestoreSupport.await;
import static com.checktime.firebase.FirestoreSupport.toInstant;
import static com.checktime.firebase.FirestoreSupport.toTimestamp;

/**
 * Tramos de trabajo de cada empleado, en {@code employees/{uid}/workSessions}.
 * Las pausas van dentro del propio documento del tramo.
 */
@Repository
public class WorkSessionRepository {

    private final Firestore db;

    public WorkSessionRepository(Firestore db) {
        this.db = db;
    }

    public Optional<WorkSession> findOpen(String uid) {
        return await(openQuery(uid).get()).getDocuments().stream().findFirst().map(WorkSessionRepository::fromDocument);
    }

    /** Tramos que empezaron a partir de {@code from}, del mas antiguo al mas reciente. */
    public List<WorkSession> findStartedSince(String uid, Instant from) {
        return list(sessions(uid).whereGreaterThanOrEqualTo("startedAt", toTimestamp(from))
                .orderBy("startedAt", Query.Direction.ASCENDING));
    }

    /** Los ultimos tramos, del mas reciente al mas antiguo. */
    public List<WorkSession> findLatest(String uid, int limit) {
        return list(sessions(uid).orderBy("startedAt", Query.Direction.DESCENDING).limit(limit));
    }

    /** Abre un tramo nuevo si no hay ninguno abierto (en una transaccion, para que no se abran dos). */
    public boolean startIfNoneOpen(String uid, Instant startedAt) {
        DocumentReference ref = sessions(uid).document();
        return await(db.runTransaction(tx -> {
            if (!tx.get(openQuery(uid)).get().isEmpty()) return false;
            tx.set(ref, toDocument(new WorkSession(ref.getId(), startedAt, null, List.of())));
            return true;
        }));
    }

    /** Aplica un cambio al tramo abierto y lo guarda, en una transaccion. */
    public void updateOpen(String uid, Consumer<WorkSession> change) {
        await(db.runTransaction(tx -> {
            List<QueryDocumentSnapshot> open = tx.get(openQuery(uid)).get().getDocuments();
            if (open.isEmpty()) throw new ClockStateException("No hay ningun fichaje en curso");
            WorkSession session = fromDocument(open.get(0));
            change.accept(session);
            tx.set(open.get(0).getReference(), toDocument(session));
            return null;
        }));
    }

    private CollectionReference sessions(String uid) {
        return db.collection("employees").document(uid).collection("workSessions");
    }

    private Query openQuery(String uid) {
        return sessions(uid).whereEqualTo("endedAt", null).limit(1);
    }

    private List<WorkSession> list(Query query) {
        return await(query.get()).getDocuments().stream().map(WorkSessionRepository::fromDocument).toList();
    }

    private static Map<String, Object> toDocument(WorkSession s) {
        List<Map<String, Object>> pauses = new ArrayList<>();
        for (PauseInterval p : s.getPauses()) {
            Map<String, Object> pause = new HashMap<>();
            pause.put("startedAt", toTimestamp(p.getStartedAt()));
            pause.put("endedAt", toTimestamp(p.getEndedAt()));
            pauses.add(pause);
        }
        Map<String, Object> doc = new HashMap<>();
        doc.put("startedAt", toTimestamp(s.getStartedAt()));
        doc.put("endedAt", toTimestamp(s.getEndedAt())); // null explicito: asi se puede buscar el tramo abierto
        doc.put("pauses", pauses);
        return doc;
    }

    @SuppressWarnings("unchecked")
    private static WorkSession fromDocument(DocumentSnapshot doc) {
        List<PauseInterval> pauses = new ArrayList<>();
        Object raw = doc.get("pauses");
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                Map<String, Object> p = (Map<String, Object>) item;
                pauses.add(new PauseInterval(toInstant((Timestamp) p.get("startedAt")), toInstant((Timestamp) p.get("endedAt"))));
            }
        }
        return new WorkSession(doc.getId(), toInstant(doc.getTimestamp("startedAt")),
                toInstant(doc.getTimestamp("endedAt")), pauses);
    }
}
