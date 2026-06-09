package ua.tqs.tocanet.sportequipmentrenting.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;

public interface SPERepositoryJpa extends JpaRepository<Equipment, Long> {

    Page<Equipment> findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
            String name, String description, Pageable pageable
    );

    List<Equipment> findByOwnerId(Long ownerId);
}
