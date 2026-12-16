package com.checktime.clock;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/clock")
public class ClockController {

    private final ClockService service;

    public ClockController(ClockService service) {
        this.service = service;
    }

    @GetMapping
    public ClockStatus status() {
        return service.status();
    }

    @GetMapping("/history")
    public List<ClockEvent> history() {
        return service.history();
    }

    @PostMapping("/start")
    public ClockStatus start() {
        return service.start();
    }

    @PostMapping("/pause")
    public ClockStatus pause() {
        return service.pause();
    }

    @PostMapping("/resume")
    public ClockStatus resume() {
        return service.resume();
    }

    @PostMapping("/stop")
    public ClockStatus stop() {
        return service.stop();
    }

    @ExceptionHandler(ClockStateException.class)
    public ProblemDetail handleClockState(ClockStateException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }
}
