package com.checktime.team;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api")
public class TeamController {

    private final EmployeeService service;

    public TeamController(EmployeeService service) {
        this.service = service;
    }

    @GetMapping("/team/me")
    public EmployeeView me() {
        return service.me();
    }

    public record ProfileRequest(String firstName, String lastName, String jobTitle) {
    }

    @PutMapping("/team/me")
    public EmployeeView updateMe(@RequestBody ProfileRequest body) {
        return service.updateMe(body.firstName(), body.lastName(), body.jobTitle());
    }

    @PutMapping(path = "/team/me/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public EmployeeView setMyPhoto(@RequestParam("file") MultipartFile file) throws IOException {
        return service.setMyPhoto(file.getBytes(), file.getContentType());
    }

    @DeleteMapping("/team/me/photo")
    public EmployeeView removeMyPhoto() {
        return service.removeMyPhoto();
    }

    @GetMapping("/team/colleagues")
    public List<EmployeeView> colleagues() {
        return service.colleagues();
    }

    /** La URL lleva la version de la foto, asi que se puede cachear mucho tiempo. */
    @GetMapping("/employees/{id}/photo")
    public ResponseEntity<byte[]> photo(@PathVariable("id") long id) {
        return service.withPhoto(id)
                .map(e -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(e.getPhotoContentType()))
                        .cacheControl(CacheControl.maxAge(Duration.ofDays(365)))
                        .body(e.getPhoto()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail badRequest(IllegalArgumentException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
}
