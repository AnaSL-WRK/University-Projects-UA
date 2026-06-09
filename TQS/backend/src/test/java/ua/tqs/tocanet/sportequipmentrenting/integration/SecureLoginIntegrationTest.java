package ua.tqs.tocanet.sportequipmentrenting.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.LoginRequest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SecureLoginIntegrationTest {

    @Autowired
    private TestRestTemplate rest;

    private String baseUrl() {
        return "";
    }

    // ------------------------------------------------------------------
    // LOGIN
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Login com credenciais inválidas deve devolver 403 (config atual)")
    void loginWithInvalidCredentials_returns403() {
        LoginRequest req = new LoginRequest();
        req.setEmail("owner1@test.com");
        req.setPassword("WRONG_PASSWORD");

        ResponseEntity<String> resp = rest.postForEntity(
                baseUrl() + "/auth/login",
                req,
                String.class
        );

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("Login com utilizador inexistente deve devolver 403 (config atual)")
    void loginWithUnknownUser_returns403() {
        LoginRequest req = new LoginRequest();
        req.setEmail("doesnotexist@test.com");
        req.setPassword("password");

        ResponseEntity<String> resp = rest.postForEntity(
                baseUrl() + "/auth/login",
                req,
                String.class
        );

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("Login válido deve devolver 200 e JWT")
    void loginValid_returnsToken() {
        LoginRequest req = new LoginRequest();
        req.setEmail("owner1@tocanet.pt");   // existe no UserDataLoader
        req.setPassword("pass");

        ResponseEntity<String> resp = rest.postForEntity(
                baseUrl() + "/auth/login",
                req,
                String.class
        );

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).contains("token");
    }

    // ------------------------------------------------------------------
    // PROTEÇÃO DE ENDPOINTS
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Endpoint protegido sem token deve devolver 403")
    void protectedEndpointWithoutToken_returns403() {
        ResponseEntity<String> resp = rest.getForEntity(
                baseUrl() + "/owner/bookings?ownerId=1",
                String.class
        );
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("Endpoint protegido com token inválido deve devolver 403")
    void protectedEndpointWithInvalidToken_returns403() {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, "Bearer INVALID.JWT.TOKEN");
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<String> resp = rest.exchange(
                baseUrl() + "/owner/bookings?ownerId=1",
                HttpMethod.GET,
                entity,
                String.class
        );

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("Endpoint protegido com token válido mas role errada deve devolver 403")
    void protectedEndpointWithWrongRole_returns403() {
        // login como RENTER
        LoginRequest req = new LoginRequest();
        req.setEmail("renter1@tocanet.pt");
        req.setPassword("pass");

        ResponseEntity<String> loginResp = rest.postForEntity(
                baseUrl() + "/auth/login",
                req,
                String.class
        );
        assertThat(loginResp.getStatusCode()).isEqualTo(HttpStatus.OK);

        String token = extractToken(loginResp.getBody());

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<String> resp = rest.exchange(
                baseUrl() + "/owner/bookings?ownerId=1",
                HttpMethod.GET,
                entity,
                String.class
        );

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private String extractToken(String body) {
        int start = body.indexOf("\"token\":\"") + 9;
        int end = body.indexOf("\"", start);
        return body.substring(start, end);
    }
}
