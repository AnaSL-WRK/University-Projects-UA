package ua.tqs.tocanet.sportequipmentrenting.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface SPEBookingRepository extends JpaRepository<Booking, Long> {

    // Check overlap with Active (PENDING/CONFIRMED) bookings
    @Query("""
        SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END
        FROM Booking b
        WHERE b.equipment.id = :equipmentId
          AND b.status IN :statuses
          AND b.startDate <= :endDate
          AND b.endDate >= :startDate
    """)
    boolean existsOverlappingBooking(
            @Param("equipmentId") Long equipmentId,
            @Param("statuses") Collection<BookingStatus> statuses,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );


    //saber se ainda há reservas ativas para um equipamento depois de hoje
    boolean existsByEquipment_IdAndStatusInAndEndDateGreaterThanEqual(
        Long equipmentId,
        Collection<BookingStatus> statuses,
        LocalDate today
    );

    // para ir buscar a lista de bookings ativos de um equipamento (para notificar users)
    List<Booking> findByEquipment_IdAndStatusInAndEndDateGreaterThanEqual(
            Long equipmentId,
            List<BookingStatus> statuses,
            LocalDate date
    );

    //get all booking for equipment
    List<Booking> findByEquipment_Id(Long equipmentId);

    //todas as reservas de equipamentos de um owner, ordenadas por data de início
    List<Booking> findByEquipment_OwnerIdOrderByStartDateAsc(Long ownerId);

    //filtrar por estado
    List<Booking> findByEquipment_OwnerIdAndStatusOrderByStartDateAsc(Long ownerId, BookingStatus status);

    List<Booking> findByRenter_IdOrderByStartDateAsc(Long userId);

    List<Booking> findByRenter_IdAndStatusOrderByStartDateAsc(Long userId, BookingStatus status);

    List<Booking> findByStatusAndEndDateBefore(BookingStatus status, LocalDate date);

    List<Booking> findByEquipment_IdAndRatingIsNotNullOrderByEndDateDesc(Long equipmentId);
}
