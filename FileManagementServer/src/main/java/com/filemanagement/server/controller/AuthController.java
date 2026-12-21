package com.filemanagement.server.controller;

import com.filemanagement.server.dto.*;
import com.filemanagement.server.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST controller for authentication (login, register).
 * Public endpoints — no JWT required.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * POST /api/auth/login
     * Authenticate user and return JWT token.
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        try {
            AuthResponse response = authService.login(request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * POST /api/auth/register
     * Register a new user account (pending administrator ID verification).
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        try {
            UserProfileDto profile = authService.register(request);
            return ResponseEntity.ok(ApiResponse.ok(
                    "Registration submitted! Pending administrator verification of your identification.",
                    profile));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * POST /api/auth/register-with-id
     * Register a new user with identification number and optional ID document image.
     */
    @PostMapping(value = "/register-with-id", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> registerWithId(
            @RequestParam("username") String username,
            @RequestParam("email") String email,
            @RequestParam("password") String password,
            @RequestParam("fullName") String fullName,
            @RequestParam("identificationNumber") String identificationNumber,
            @RequestParam(value = "file", required = false) MultipartFile file) {
        try {
            RegisterRequest req = new RegisterRequest();
            req.setUsername(username);
            req.setEmail(email);
            req.setPassword(password);
            req.setFullName(fullName);
            req.setIdentificationNumber(identificationNumber);
            if (username == null || username.trim().length() < 3) {
                throw new RuntimeException("Username must be at least 3 characters");
            }
            if (email == null || !email.contains("@")) {
                throw new RuntimeException("Valid email is required");
            }
            if (password == null || password.length() < 6) {
                throw new RuntimeException("Password must be at least 6 characters");
            }
            if (fullName == null || fullName.trim().isEmpty()) {
                throw new RuntimeException("Full name is required");
            }
            UserProfileDto profile = authService.register(req, file);
            return ResponseEntity.ok(ApiResponse.ok(
                    "Registration submitted! Pending administrator verification of your identification.",
                    profile));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * GET /api/auth/me
     * Get current authenticated user profile (requires JWT).
     */
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(
            @RequestAttribute("currentUserId") Integer userId) {
        // This will be populated by a helper — for now, extract from security context
        return ResponseEntity.ok(ApiResponse.ok("Authenticated"));
    }
}
