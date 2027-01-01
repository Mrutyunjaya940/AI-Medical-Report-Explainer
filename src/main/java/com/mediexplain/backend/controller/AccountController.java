package com.mediexplain.backend.controller;

import com.mediexplain.backend.dto.*;
import com.mediexplain.backend.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class AccountController {
    private final AccountService accounts;

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) { return token; }

    @GetMapping("/me")
    public UserResponse me() { return accounts.me(); }

    @PatchMapping("/me/preferences")
    public UserResponse preferences(@Valid @RequestBody UserPreferenceRequest request) {
        return accounts.preferences(request);
    }

    @PostMapping("/consents")
    public ConsentResponse consent(@Valid @RequestBody ConsentRequest request) {
        return accounts.record(request);
    }
}
