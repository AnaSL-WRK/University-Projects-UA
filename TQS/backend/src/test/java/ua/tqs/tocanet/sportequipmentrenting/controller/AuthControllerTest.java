package ua.tqs.tocanet.sportequipmentrenting.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import ua.tqs.tocanet.sportequipmentrenting.auth.JwtUtil;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.AuthResponse;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.LoginRequest;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.RegisterRequest;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;
import ua.tqs.tocanet.sportequipmentrenting.service.AuthService;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = AuthController.class,
    excludeAutoConfiguration = {
        SecurityAutoConfiguration.class,
        SecurityFilterAutoConfiguration.class
    }
)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private SPEUserRepository userRepository;

    @Test
    void register_returnsTokenAndUserInfo() throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setName("Ana");
        req.setEmail("ana@example.com");
        req.setPassword("secret");
        req.setAsOwner(true);
        req.setAsRenter(false);
        req.setAsAdmin(false);

        AuthResponse resp = new AuthResponse();
        resp.setUserId(10L);
        resp.setName("Ana");
        resp.setAsOwner(true);
        resp.setAsRenter(false);
        resp.setAsAdmin(false);
        resp.setToken("jwt-reg-token");

        Mockito.when(authService.register(Mockito.any(RegisterRequest.class)))
                .thenReturn(resp);

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", is("jwt-reg-token")))
                .andExpect(jsonPath("$.userId", is(10)))
                .andExpect(jsonPath("$.name", is("Ana")))
                .andExpect(jsonPath("$.owner", is(true)))
                .andExpect(jsonPath("$.renter", is(false)))
                .andExpect(jsonPath("$.admin", is(false)));
    }

    @Test
    void login_returnsTokenAndUserInfo() throws Exception {
        LoginRequest req = new LoginRequest();
        req.setEmail("ana@example.com");
        req.setPassword("secret");

        AuthResponse resp = new AuthResponse();
        resp.setToken("jwt-login-token");
        resp.setUserId(10L);
        resp.setName("Ana");
        resp.setAsOwner(true);
        resp.setAsRenter(true);
        resp.setAsAdmin(false);

        Mockito.when(authService.login(Mockito.any(LoginRequest.class)))
                .thenReturn(resp);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", is("jwt-login-token")))
                .andExpect(jsonPath("$.userId", is(10)))
                .andExpect(jsonPath("$.owner", is(true)))
                .andExpect(jsonPath("$.renter", is(true)));
    }

    @Test
    void register_whenBodyInvalid_returnsBadRequest() throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setName(""); // invalid

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }
}
