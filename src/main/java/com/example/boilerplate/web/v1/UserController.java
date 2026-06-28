package com.example.boilerplate.web.v1;

import com.example.boilerplate.common.api.ApiResponse;
import com.example.boilerplate.common.api.PageResponse;
import com.example.boilerplate.domain.user.UserService;
import com.example.boilerplate.domain.user.dto.UpdateUserRequest;
import com.example.boilerplate.domain.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "User management")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(summary = "List users with pagination")
    public Mono<ApiResponse<PageResponse<UserResponse>>> listUsers(
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return userService.listUsers(pageable)
                .map(PageResponse::from)
                .flatMap(page -> Mono.deferContextual(ctx ->
                        Mono.just(ApiResponse.ok(page, ctx))));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(summary = "Get a user by ID")
    public Mono<ApiResponse<UserResponse>> getUser(
            @Parameter(description = "User UUID") @PathVariable UUID id) {
        return userService.findById(id)
                .flatMap(user -> Mono.deferContextual(ctx ->
                        Mono.just(ApiResponse.ok(user, ctx))));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(summary = "Update a user's profile fields")
    public Mono<ApiResponse<UserResponse>> updateUser(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRequest request) {
        return userService.update(id, request)
                .flatMap(user -> Mono.deferContextual(ctx ->
                        Mono.just(ApiResponse.ok(user, ctx))));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a user (ADMIN only)")
    public Mono<Void> deleteUser(@PathVariable UUID id) {
        return userService.delete(id);
    }
}
