package workflow.example.demo.controller;


import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import workflow.example.demo.model.dto.acteurNum1.AuthResponse;
import workflow.example.demo.model.dto.acteurNum1.AuthUserResponse;
import workflow.example.demo.model.dto.acteurNum1.LoginRequest;
import workflow.example.demo.model.dto.acteurNum1.RegisterRequest;
import workflow.example.demo.model.security.CustomUserDetails;
import workflow.example.demo.service.AuthService;


@RestController
@RequestMapping("/api/auth")
public class authController {

    private final AuthService authService;


    public authController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @org.springframework.web.bind.annotation.GetMapping("/me")
    public AuthUserResponse getCurrentUser(@AuthenticationPrincipal CustomUserDetails principal) {
        return authService.getCurrentUser(principal.getUser().getEmail());
    }
}
