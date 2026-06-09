package ua.tqs.tocanet.sportequipmentrenting.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import ua.tqs.tocanet.sportequipmentrenting.model.User;

public interface SPEUserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
}