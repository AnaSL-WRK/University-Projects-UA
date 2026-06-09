package ua.tqs.tocanet.sportequipmentrenting.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ua.tqs.tocanet.sportequipmentrenting.auth.JwtUtil;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.AuthResponse;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.LoginRequest;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.RegisterRequest;
import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private SPEUserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthService authService;

    // ---------- REGISTER ----------

    @Test
    void register_whenEmailAlreadyRegistered_throwsConflict() {
        RegisterRequest req = new RegisterRequest();
        req.setName("Ana");
        req.setEmail("ana@example.com");
        req.setPassword("secret");
        req.setAsOwner(true); //um, role

        when(userRepository.findByEmail("ana@example.com"))
                .thenReturn(Optional.of(new User()));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.register(req));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Email já registado"));

        verify(userRepository).findByEmail("ana@example.com");
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_whenNoRoleSelected_throwsBadRequest() {
        RegisterRequest req = new RegisterRequest();
        req.setName("Ana");
        req.setEmail("ana@example.com");
        req.setPassword("secret");
        //todos os roles false
        req.setAsOwner(false);
        req.setAsRenter(false);
        req.setAsAdmin(false);

        when(userRepository.findByEmail("ana@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.register(req));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Pelo menos um"));

        verify(userRepository).findByEmail("ana@example.com");
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_happyPath_createsUser_andReturnsToken() {
        RegisterRequest req = new RegisterRequest();
        req.setName("Ana");
        req.setEmail("ana@example.com");
        req.setPassword("secret");
        req.setAsOwner(true);
        req.setAsRenter(false);
        req.setAsAdmin(false);

        when(userRepository.findByEmail("ana@example.com"))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode("secret"))
                .thenReturn("ENC_SECRET");

        // simula save: adiciona ID e devolve a mesma instância
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User u = invocation.getArgument(0);
                    u.setId(42L);
                    return u;
                });

        when(jwtUtil.generateToken(any(User.class)))
                .thenReturn("FAKE_JWT_TOKEN");

        AuthResponse resp = authService.register(req);

        assertNotNull(resp);
        assertEquals(42L, resp.getUserId());
        assertEquals("Ana", resp.getName());
        assertEquals("ana@example.com", resp.getEmail());
        assertTrue(resp.isOwner());
        assertFalse(resp.isRenter());
        assertFalse(resp.isAdmin());
        assertEquals("FAKE_JWT_TOKEN", resp.getToken());

        verify(userRepository).findByEmail("ana@example.com");
        verify(passwordEncoder).encode("secret");
        verify(userRepository).save(any(User.class));
        verify(jwtUtil).generateToken(any(User.class));
    }

    // ---------- LOGIN ----------

    @Test
    void login_whenUserNotFound_throwsUnauthorized() {
        LoginRequest req = new LoginRequest();
        req.setEmail("unknown@example.com");
        req.setPassword("whatever");

        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.login(req));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Credenciais inválidas"));

        verify(userRepository).findByEmail("unknown@example.com");
        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtUtil, never()).generateToken(any());
    }

    @Test
    void login_whenPasswordIncorrect_throwsUnauthorized() {
        LoginRequest req = new LoginRequest();
        req.setEmail("ana@example.com");
        req.setPassword("wrong-pass");

        User user = new User();
        user.setId(10L);
        user.setName("Ana");
        user.setEmail("ana@example.com");
        user.setPassword("ENC_PW"); // password codificada
        user.setOwner(true);
        user.setRenter(false);
        user.setAdmin(false);

        when(userRepository.findByEmail("ana@example.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("wrong-pass", "ENC_PW"))
                .thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.login(req));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Credenciais inválidas"));

        verify(userRepository).findByEmail("ana@example.com");
        verify(passwordEncoder).matches("wrong-pass", "ENC_PW");
        verify(jwtUtil, never()).generateToken(any());
    }

    @Test
    void login_happyPath_returnsAuthResponseWithToken() {
        LoginRequest req = new LoginRequest();
        req.setEmail("ana@example.com");
        req.setPassword("secret");

        User user = new User();
        user.setId(5L);
        user.setName("Ana");
        user.setEmail("ana@example.com");
        user.setPassword("ENC_PW");
        user.setOwner(true);
        user.setRenter(true);
        user.setAdmin(false);

        when(userRepository.findByEmail("ana@example.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("secret", "ENC_PW"))
                .thenReturn(true);

        when(jwtUtil.generateToken(user))
                .thenReturn("JWT_LOGIN");

        AuthResponse resp = authService.login(req);

        assertNotNull(resp);
        assertEquals(5L, resp.getUserId());
        assertEquals("Ana", resp.getName());
        assertEquals("ana@example.com", resp.getEmail());
        assertTrue(resp.isOwner());
        assertTrue(resp.isRenter());
        assertFalse(resp.isAdmin());
        assertEquals("JWT_LOGIN", resp.getToken());

        verify(userRepository).findByEmail("ana@example.com");
        verify(passwordEncoder).matches("secret", "ENC_PW");
        verify(jwtUtil).generateToken(user);
    }
}
