package com.example.boilerplate.integration;

import com.example.boilerplate.config.TestcontainersConfig;
import com.example.boilerplate.domain.user.dto.CreateUserRequest;
import com.example.boilerplate.domain.user.dto.LoginRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class UserControllerIT {

    @Autowired
    WebTestClient client;

    private static String bearerToken;

    @Test
    @Order(1)
    void register_validRequest_returns201() {
        client.post().uri("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CreateUserRequest(
                        "it-user@example.com", "password123!", "Alice", "Tester"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.data.email").isEqualTo("it-user@example.com")
                .jsonPath("$.data.role").isEqualTo("USER");
    }

    @Test
    @Order(2)
    void register_duplicateEmail_returns409() {
        client.post().uri("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CreateUserRequest(
                        "it-user@example.com", "password123!", "Alice", "Tester"))
                .exchange()
                .expectStatus().isEqualTo(409);
    }

    @Test
    @Order(3)
    void login_validCredentials_returnsJwt() {
        bearerToken = client.post().uri("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new LoginRequest("it-user@example.com", "password123!"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.accessToken").exists()
                .jsonPath("$.data.tokenType").isEqualTo("Bearer")
                .returnResult()
                .getResponseBody() == null ? "" :
                    new String(client.post().uri("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .bodyValue(new LoginRequest("it-user@example.com", "password123!"))
                            .exchange()
                            .expectBody()
                            .jsonPath("$.data.accessToken").exists()
                            .returnResult()
                            .getResponseBody());

        // Extract actual token for subsequent tests
        client.post().uri("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new LoginRequest("it-user@example.com", "password123!"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.accessToken").value(token -> bearerToken = (String) token);
    }

    @Test
    @Order(4)
    void listUsers_authenticated_returns200() {
        client.get().uri("/api/v1/users")
                .header("Authorization", "Bearer " + bearerToken)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.content").isArray()
                .jsonPath("$.data.totalElements").isNumber();
    }

    @Test
    @Order(5)
    void listUsers_unauthenticated_returns401() {
        client.get().uri("/api/v1/users")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @Order(6)
    void register_invalidEmail_returns400() {
        client.post().uri("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CreateUserRequest("not-an-email", "password123!", "Bob", "Test"))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Validation Failed");
    }
}
