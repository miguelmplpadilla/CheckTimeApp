package com.checktime.firebase;

import com.google.api.core.ApiFuture;
import com.google.cloud.Timestamp;

import java.time.Instant;
import java.util.concurrent.ExecutionException;

/** Utilidades para trabajar con el cliente de Firestore, que es asincrono. */
public final class FirestoreSupport {

    private FirestoreSupport() {
    }

    /** Espera el resultado de una operacion de Firestore. */
    public static <T> T await(ApiFuture<T> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FirestoreException("Operacion de Firestore interrumpida", e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            if (cause instanceof RuntimeException re) throw re;
            throw new FirestoreException("Error de Firestore: " + cause.getMessage(), cause);
        }
    }

    public static Timestamp toTimestamp(Instant instant) {
        return instant == null ? null : Timestamp.ofTimeSecondsAndNanos(instant.getEpochSecond(), instant.getNano());
    }

    public static Instant toInstant(Timestamp timestamp) {
        return timestamp == null ? null : Instant.ofEpochSecond(timestamp.getSeconds(), timestamp.getNanos());
    }

    public static class FirestoreException extends RuntimeException {
        FirestoreException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
