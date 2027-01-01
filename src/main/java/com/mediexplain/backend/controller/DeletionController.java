package com.mediexplain.backend.controller;

import com.mediexplain.backend.dto.DeletionRequestResponse;
import com.mediexplain.backend.service.DeletionService;
import jakarta.servlet.http.HttpSession;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class DeletionController {
    private final DeletionService service;

    @DeleteMapping("/reports/{id}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public DeletionRequestResponse report(@PathVariable UUID id) { return service.start(id); }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public DeletionRequestResponse account(HttpSession session) {
        var response = service.start(null);
        session.invalidate();
        return response;
    }

    @GetMapping("/deletion-requests/{id}")
    public DeletionRequestResponse status(@PathVariable UUID id) { return service.status(id); }
}
