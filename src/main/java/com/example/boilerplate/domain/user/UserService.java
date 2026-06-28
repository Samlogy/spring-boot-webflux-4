package com.example.boilerplate.domain.user;

import com.example.boilerplate.common.exception.AppException;
import com.example.boilerplate.domain.user.dto.*;
import com.example.boilerplate.security.jwt.JwtProperties;
import com.example.boilerplate.security.jwt.JwtService;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            JwtProperties jwtProperties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
    }

    @Transactional
    public Mono<UserResponse> register(CreateUserRequest request) {
        return userRepository.existsByEmail(request.email())
                .flatMap(exists -> {
                    if (exists) {
                        return Mono.error(new AppException.ConflictException(
                                "Email already registered: " + request.email()));
                    }
                    User user = new User();
                    user.setEmail(request.email());
                    user.setPasswordHash(passwordEncoder.encode(request.password()));
                    user.setFirstName(request.firstName());
                    user.setLastName(request.lastName());
                    user.setRole("USER");
                    return userRepository.save(user);
                })
                .map(UserResponse::from);
    }

    public Mono<AuthResponse> login(LoginRequest request) {
        return userRepository.findByEmail(request.email())
                .switchIfEmpty(Mono.error(new AppException.UnauthorizedException("Invalid credentials")))
                .flatMap(user -> {
                    if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
                        return Mono.error(new AppException.UnauthorizedException("Invalid credentials"));
                    }
                    String token = jwtService.generateToken(user.getEmail(), user.getRole());
                    return Mono.just(AuthResponse.bearer(token, jwtProperties.expirationMs()));
                });
    }

    public Mono<PageImpl<UserResponse>> listUsers(Pageable pageable) {
        return userRepository.findAllBy(pageable)
                .map(UserResponse::from)
                .collectList()
                .zipWith(userRepository.count())
                .map(tuple -> new PageImpl<>(tuple.getT1(), pageable, tuple.getT2()));
    }

    public Mono<UserResponse> findById(UUID id) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new AppException.ResourceNotFoundException("User", id)))
                .map(UserResponse::from);
    }

    @Transactional
    public Mono<UserResponse> update(UUID id, UpdateUserRequest request) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new AppException.ResourceNotFoundException("User", id)))
                .flatMap(user -> {
                    if (request.firstName() != null) user.setFirstName(request.firstName());
                    if (request.lastName() != null) user.setLastName(request.lastName());
                    return userRepository.save(user);
                })
                .map(UserResponse::from);
    }

    @Transactional
    public Mono<Void> delete(UUID id) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new AppException.ResourceNotFoundException("User", id)))
                .flatMap(userRepository::delete);
    }
}
