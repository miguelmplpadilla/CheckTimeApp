package com.checktime.notification;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.WriteBatch;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.checktime.firebase.FirestoreSupport.await;
import static com.checktime.firebase.FirestoreSupport.toInstant;
import static com.checktime.firebase.FirestoreSupport.toTimestamp;

/**
 * Notificaciones en {@code notifications}. Se separan por tipo en memoria para que las consultas solo filtren y
 * ordenen por la fecha (con indices de un campo, que Firestore crea solo).
 */
@Repository
public class NotificationRepository {

    private static final String COLLECTION = "notifications";
    /** Margen para que, tras separar por tipo, sigan quedando suficientes de cada uno. */
    private static final int FETCH = 100;

    private final Firestore db;

    public NotificationRepository(Firestore db) {
        this.db = db;
    }

    public void saveAll(List<Notification> notifications) {
        WriteBatch batch = db.batch();
        for (Notification n : notifications) {
            DocumentReference ref = db.collection(COLLECTION).document();
            batch.set(ref, toDocument(n));
            n.assignId(ref.getId());
        }
        await(batch.commit());
    }

    public boolean isEmpty() {
        return await(db.collection(COLLECTION).limit(1).get()).isEmpty();
    }

    /** Las proximas de ese tipo desde {@code from}, de la mas cercana a la mas lejana. */
    public List<Notification> findUpcoming(NotificationType type, Instant from, int limit) {
        return find(db.collection(COLLECTION).whereGreaterThanOrEqualTo("date", toTimestamp(from))
                .orderBy("date", Query.Direction.ASCENDING), type, limit);
    }

    /** Las ultimas de ese tipo hasta {@code until}, de la mas reciente a la mas antigua. */
    public List<Notification> findLatest(NotificationType type, Instant until, int limit) {
        return find(db.collection(COLLECTION).whereLessThanOrEqualTo("date", toTimestamp(until))
                .orderBy("date", Query.Direction.DESCENDING), type, limit);
    }

    private List<Notification> find(Query byDate, NotificationType type, int limit) {
        return await(byDate.limit(FETCH).get()).getDocuments().stream()
                .map(NotificationRepository::fromDocument)
                .filter(n -> n.getType() == type)
                .limit(limit)
                .toList();
    }

    private static Map<String, Object> toDocument(Notification n) {
        Map<String, Object> doc = new HashMap<>();
        doc.put("type", n.getType().name());
        doc.put("title", n.getTitle());
        doc.put("message", n.getMessage());
        doc.put("date", toTimestamp(n.getDate()));
        return doc;
    }

    private static Notification fromDocument(DocumentSnapshot doc) {
        return new Notification(doc.getId(), NotificationType.valueOf(doc.getString("type")), doc.getString("title"),
                doc.getString("message"), toInstant(doc.getTimestamp("date")));
    }
}
