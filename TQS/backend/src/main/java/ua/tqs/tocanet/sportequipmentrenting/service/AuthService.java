package ua.tqs.tocanet.sportequipmentrenting.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.AuthResponse;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.LoginRequest;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.RegisterRequest;
import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;
import ua.tqs.tocanet.sportequipmentrenting.auth.JwtUtil;

import java.util.Optional;

@Service
public class AuthService {

    private final SPEUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(SPEUserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public AuthResponse register(RegisterRequest req) {
        //email já usado?
        if (userRepository.findByEmail(req.getEmail()).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email já registado"
            );
        }

        //garantir que pelo menos um role está true
        if (!Boolean.TRUE.equals(req.isOwner())
                && !Boolean.TRUE.equals(req.isRenter())
                && !Boolean.TRUE.equals(req.isAdmin())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Pelo menos um dos papéis (owner/renter/admin) deve estar ativo"
            );
        }

        User u = new User();
        u.setName(req.getName());
        u.setEmail(req.getEmail());
        u.setPassword(passwordEncoder.encode(req.getPassword()));
        u.setOwner(Boolean.TRUE.equals(req.isOwner()));
        u.setRenter(Boolean.TRUE.equals(req.isRenter()));
        u.setAdmin(Boolean.TRUE.equals(req.isAdmin()));

        User saved = userRepository.save(u);

        String token = jwtUtil.generateToken(saved);

        return new AuthResponse(
                saved.getId(),
                saved.getName(),
                saved.getEmail(),
                saved.isOwner(),
                saved.isRenter(),
                saved.isAdmin(),
                token
        );
    }

    public AuthResponse login(LoginRequest req) {
        Optional<User> opt = userRepository.findByEmail(req.getEmail());
        if (opt.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Credenciais inválidas"
            );
        }

        User user = opt.get();
        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Credenciais inválidas"
            );
        }

        String token = jwtUtil.generateToken(user);

        return new AuthResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.isOwner(),
                user.isRenter(),
                user.isAdmin(),
                token
        );
    }
}
