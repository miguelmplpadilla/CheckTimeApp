package com.checktime.leave;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static com.checktime.firebase.FirestoreSupport.await;
import static com.checktime.firebase.FirestoreSupport.toInstant;
import static com.checktime.firebase.FirestoreSupport.toTimestamp;

/**
 * Solicitudes de dias libres en {@code leaveRequests}. Las fechas se guardan como texto ISO (aaaa-mm-dd) y cada
 * solicitud lleva los años que toca ({@code years}): asi se busca por año sin necesitar indices compuestos.
 */
@Repository
public class LeaveRequestRepository {

    private static final String COLLECTION = "leaveRequests";

    private final Firestore db;

    public LeaveRequestRepository(Firestore db) {
        this.db = db;
    }

    public LeaveRequest save(LeaveRequest r) {
        DocumentReference ref = r.getId() == null
                ? db.collection(COLLECTION).document()
                : db.collection(COLLECTION).document(r.getId());
        await(ref.set(toDocument(r)));
        r.assignId(ref.getId());
        return r;
    }

    /** Solicitudes del empleado que se solapan con el periodo (las rechazadas no cuentan). */
    public List<LeaveRequest> findOverlapping(String employeeId, LocalDate start, LocalDate end) {
        return touching(start, end).stream()
                .filter(r -> r.getEmployeeId().equals(employeeId) && r.getStatus() != LeaveStatus.REJECTED)
                .toList();
    }

    /** Solicitudes del empleado que tocan el periodo, de la mas reciente a la mas antigua. */
    public List<LeaveRequest> findTouching(String employeeId, LocalDate from, LocalDate to) {
        return touching(from, to).stream()
                .filter(r -> r.getEmployeeId().equals(employeeId))
                .sorted(Comparator.comparing(LeaveRequest::getStartDate).reversed())
                .toList();
    }

    /** Solicitudes no rechazadas de todo el equipo que tocan el periodo. */
    public List<LeaveRequest> findTeamTouching(LocalDate from, LocalDate to) {
        return touching(from, to).stream().filter(r -> r.getStatus() != LeaveStatus.REJECTED).toList();
    }

    public boolean existsByEmployee(String employeeId) {
        return !await(db.collection(COLLECTION).whereEqualTo("employeeId", employeeId).limit(1).get()).isEmpty();
    }

    private List<LeaveRequest> touching(LocalDate from, LocalDate to) {
        List<Long> years = years(from, to);
        List<LeaveRequest> result = new ArrayList<>();
        // array-contains-any admite hasta 30 valores; los periodos que se consultan son de uno o dos años.
        for (int i = 0; i < years.size(); i += 30) {
            List<Long> chunk = years.subList(i, Math.min(i + 30, years.size()));
            await(db.collection(COLLECTION).whereArrayContainsAny("years", new ArrayList<>(chunk)).get())
                    .getDocuments().stream()
                    .map(LeaveRequestRepository::fromDocument)
                    .filter(r -> r.touches(from, to))
                    .filter(r -> result.stream().noneMatch(x -> x.getId().equals(r.getId())))
                    .forEach(result::add);
        }
        return result;
    }

    private static List<Long> years(LocalDate from, LocalDate to) {
        return IntStream.rangeClosed(from.getYear(), to.getYear()).mapToObj(y -> (long) y).toList();
    }

    private static Map<String, Object> toDocument(LeaveRequest r) {
        Map<String, Object> doc = new HashMap<>();
        doc.put("employeeId", r.getEmployeeId());
        doc.put("type", r.getType().name());
        doc.put("startDate", r.getStartDate().toString());
        doc.put("endDate", r.getEndDate().toString());
        doc.put("years", years(r.getStartDate(), r.getEndDate()));
        doc.put("workingDays", r.getWorkingDays());
        doc.put("status", r.getStatus().name());
        doc.put("createdAt", toTimestamp(r.getCreatedAt()));
        doc.put("message", r.getMessage());
        doc.put("approverName", r.getApproverName());
        return doc;
    }

    private static LeaveRequest fromDocument(DocumentSnapshot doc) {
        Long workingDays = doc.getLong("workingDays");
        return new LeaveRequest(doc.getId(), doc.getString("employeeId"),
                LeaveType.valueOf(doc.getString("type")),
                LocalDate.parse(doc.getString("startDate")), LocalDate.parse(doc.getString("endDate")),
                workingDays == null ? 0 : workingDays.intValue(),
                LeaveStatus.valueOf(doc.getString("status")),
                toInstant(doc.getTimestamp("createdAt")), doc.getString("message"), doc.getString("approverName"));
    }
}
