package com.matrixova.auth.controller;

import com.matrixova.auth.dto.AuthResponse;
import com.matrixova.auth.dto.LoginRequest;
import com.matrixova.auth.dto.RefreshTokenRequest;
import com.matrixova.auth.dto.RegisterRequest;
import com.matrixova.auth.service.AuthService;
import com.matrixova.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication & Identity", description = "Endpoints for registration, login, token refresh, and user context")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register a new user and organization", description = "Creates a global user account, creates the tenant organization, seeds owner roles and returns JWT credentials")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user credentials", description = "Validates email and password, resolves organization membership, and issues access & refresh tokens")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping("/refresh-token")
    @Operation(summary = "Rotate refresh token and issue new access token", description = "Validates the refresh token, performs cryptographic token family rotation, and issues a fresh access token")
    public ResponseEntity<ApiResponse<AuthResponse>> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refreshToken(request);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke user refresh token", description = "Invalidates the active refresh token session")
    public ResponseEntity<ApiResponse<String>> logout(@RequestBody(required = false) RefreshTokenRequest request) {
        if (request != null) {
            authService.logout(request.getRefreshToken());
        }
        return ResponseEntity.ok(ApiResponse.ok("Successfully logged out"));
    }

    @GetMapping("/me")
    @Operation(summary = "Get current authenticated user context", description = "Returns active user profile and list of all accessible organization memberships")
    public ResponseEntity<ApiResponse<AuthResponse>> getCurrentUser() {
        AuthResponse response = authService.getCurrentUserContext();
        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}
