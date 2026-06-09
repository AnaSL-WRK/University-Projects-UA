package ua.tqs.tocanet.sportequipmentrenting.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final SPEUserRepository userRepository;

    public JwtAuthenticationFilter(JwtUtil jwtUtil,
                                   SPEUserRepository userRepository) {
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        //Se ja houver auth, segue
        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = resolveToken(request);

        if (token != null) {
            try {
                //valida assinatura / expiração
                if (!jwtUtil.validateToken(token)) {
                    filterChain.doFilter(request, response);
                    return;
                }

                //userId do subject
                Long userId = jwtUtil.getUserIdFromToken(token);
                if (userId == null) {
                    filterChain.doFilter(request, response);
                    return;
                }

                Optional<User> opt = userRepository.findById(userId);
                if (opt.isEmpty()) {
                    filterChain.doFilter(request, response);
                    return;
                }

                User user = opt.get();

                //construir authorities com base nos booleans
                List<SimpleGrantedAuthority> authorities = new ArrayList<>();
                if (user.isOwner()) {
                    authorities.add(new SimpleGrantedAuthority("OWNER"));
                }
                if (user.isRenter()) {
                    authorities.add(new SimpleGrantedAuthority("RENTER"));
                }
                if (user.isAdmin()) {
                    authorities.add(new SimpleGrantedAuthority("ADMIN"));
                }

                UsernamePasswordAuthenticationToken authToken =
                        new UsernamePasswordAuthenticationToken(
                                user,           // principal
                                null,           // credentials
                                authorities     // roles
                        );

                authToken.setDetails(
                        new WebAuthenticationDetailsSource().buildDetails(request)
                );

                SecurityContextHolder.getContext().setAuthentication(authToken);

            } catch (Exception ex) {
                // Token inválido / mal formado, ignora e segue sem autenticação
            }
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Extrai o token do header Authorization: Bearer xxx
     */
    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            return null;
        }
        return header.substring(7);
    }

    /**
     * Paths que NÃO passam pelo filtro de JWT (login, register, ficheiros estáticos, etc).
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.startsWith("/auth/")      // login, register
                || path.startsWith("/css/")
                || path.startsWith("/js/")
                || path.startsWith("/images/")
                || path.startsWith("/favicon")
                || path.equals("/")
                || path.endsWith(".html");
    }
}
