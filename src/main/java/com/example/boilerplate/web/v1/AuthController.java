package com.example.boilerplate.web.v1;

import com.example.boilerplate.common.api.ApiResponse;
import com.example.boilerplate.domain.user.UserService;
import com.example.boilerplate.domain.user.dto.AuthResponse;
import com.example.boilerplate.domain.user.dto.CreateUserRequest;
import com.example.boilerplate.domain.user.dto.LoginRequest;
import com.example.boilerplate.domain.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Register and obtain JWT tokens")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new user account")
    public Mono<ApiResponse<UserResponse>> register(@Valid @RequestBody CreateUserRequest request) {
        return userService.register(request)
                .flatMap(user -> Mono.deferContextual(ctx ->
                        Mono.just(ApiResponse.created(user, ctx))));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate and receive a JWT bearer token")
    public Mono<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        return userService.login(request)
                .flatMap(auth -> Mono.deferContextual(ctx ->
                        Mono.just(ApiResponse.ok(auth, ctx))));
    }
}
