package com.checktime.clock;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface WorkSessionRepository extends JpaRepository<WorkSession, Long> {

    Optional<WorkSession> findFirstByEndedAtIsNull();

    List<WorkSession> findByStartedAtGreaterThanEqualOrderByStartedAtAsc(Instant from);

    List<WorkSession> findTop50ByOrderByStartedAtDesc();
}
