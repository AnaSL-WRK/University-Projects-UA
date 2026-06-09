package ua.tqs.tocanet.sportequipmentrenting.service;

import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.BookingFeedbackRequest;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.CreateBookingRequest;
import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;

import java.time.LocalDate;
import java.util.List;

@Service
public class BookingService {

    private final SPEBookingRepository bookingRepository;
    private final SPEUserRepository userRepository;
    private final SPERepositoryJpa equipmentRepository;
    private final NotificationService notificationService;

    public BookingService(SPEBookingRepository bookingRepository,
                          SPERepositoryJpa equipmentRepository,
                          SPEUserRepository userRepository,
                          NotificationService notificationService) {

        this.bookingRepository = bookingRepository;
        this.equipmentRepository = equipmentRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    //create a booking
    @Transactional
    public Booking createBooking(CreateBookingRequest request) throws ResponseStatusException, IllegalStateException {

        if (request.getEquipmentId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "equipmentId is required");
        }
        if (request.getStartDate() == null || request.getEndDate() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "startDate and endDate are required");
        }
        if (request.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId is required");
        }


        Equipment equipment = equipmentRepository.findById(request.getEquipmentId())
                        .orElseThrow(() ->
                                new ResponseStatusException(HttpStatus.NOT_FOUND,
                                        "Equipment not found with id: " + request.getEquipmentId()));

        
        if (equipment.getAvailabilityStatus() != EquipmentAvailability.AVAILABLE) {
            throw new IllegalStateException("Equipment is not available for booking");
        }


        LocalDate start;
        LocalDate end;

        try {
            start = LocalDate.parse(request.getStartDate());
            end = LocalDate.parse(request.getEndDate());
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid date format");
        }

        if (end.isBefore(start)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "End date must be after or equal to start date");
        }


    
        User user = userRepository.findById(request.getUserId())
            .orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "User not found with id: " + request.getUserId()));


        boolean conflict = bookingRepository.existsOverlappingBooking(
                equipment.getId(),
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED),
                start,
                end
        );

        if (conflict) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Equipment is already booked for the selected dates");
        }

        Booking booking = new Booking();
        booking.setEquipment(equipment);
        booking.setRenter(user);
        booking.setStartDate(start);
        booking.setEndDate(end);
        booking.setStatus(BookingStatus.PENDING);

        Booking saved = bookingRepository.save(booking);

        //notificar owner que houve novo booking
        notificationService.notifyOwnerBookingCreated(saved);

        equipmentRepository.save(equipment);

        return saved;
    }

    //cancel a booking
    @Transactional
    public void cancelBooking(Long bookingId, Long userId) throws ResponseStatusException {

        if (bookingId == null || userId == null ) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "bookingId and userId are required");
        }

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND,
                                "Booking not found with id: " + bookingId));


        //so o user que reservou pode cancelar 
        if (!booking.getRenter().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You can only cancel your own bookings");
        }


        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Booking is already cancelled");
        }

        //mudar para cancelada
        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        //notificar owner que foi cancelada
        notificationService.notifyOwnerBookingCancelled(booking);

    }

    @Transactional
    public List<Booking> getBookingsByEquipment(Long equipmentId) throws ResponseStatusException {
        if (equipmentId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "equipmentId is required");
        }

        equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Equipment not found with id: " + equipmentId
                ));

        updatePastBookings();

        return bookingRepository.findByEquipment_Id(equipmentId);
    }


    @Transactional
    public List<Booking> getBookingsForOwner(Long ownerId, BookingStatus status) {
        if (ownerId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ownerId is required");
        }

        userRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found with id: " + ownerId
                ));
        updatePastBookings();

        if (status != null) {
            return bookingRepository
                    .findByEquipment_OwnerIdAndStatusOrderByStartDateAsc(ownerId, status);
        } else {
            return bookingRepository
                    .findByEquipment_OwnerIdOrderByStartDateAsc(ownerId);
        }
    }



    @Transactional
    public Booking approveBooking(Long bookingId, Long ownerId) {
        if (bookingId == null || ownerId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "bookingId and ownerId are required");
        }

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Booking not found with id: " + bookingId
                ));

        Equipment eq = booking.getEquipment();
        if (!eq.getOwnerId().equals(ownerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only the owner of the equipment can approve this booking");
        }

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Booking is not in PENDING state");
        }

        booking.setStatus(BookingStatus.CONFIRMED);
        Booking saved = bookingRepository.save(booking);

        //NOTIFICAR USER
        notificationService.notifyUserBookingStatusChanged(saved);

        return saved;
    }

    @Transactional
    public Booking rejectBooking(Long bookingId, Long ownerId) {
        if (bookingId == null || ownerId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "bookingId and ownerId are required");
        }

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Booking not found with id: " + bookingId
                ));

        Equipment eq = booking.getEquipment();
        if (!eq.getOwnerId().equals(ownerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only the owner of the equipment can reject this booking");
        }

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Booking is not in PENDING state");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        Booking saved = bookingRepository.save(booking);

        // NOTIFICAR USER
        notificationService.notifyUserBookingStatusChanged(saved);

        return saved;
    }


    @Transactional
    public List<Booking> getBookingsForUser(Long userId, BookingStatus statusFilter) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId is required");
        }

        userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found with id: " + userId
                ));

        updatePastBookings();

        List<Booking> list;
        if (statusFilter != null) {
            list = bookingRepository.findByRenter_IdAndStatusOrderByStartDateAsc(userId, statusFilter);
        } else {
            list = bookingRepository.findByRenter_IdOrderByStartDateAsc(userId);
        }

        return list;
    }

    @Transactional
    public void updatePastBookings() {
        LocalDate today = LocalDate.now();

        List<Booking> toPast = bookingRepository
                .findByStatusAndEndDateBefore(BookingStatus.CONFIRMED, today);

        if (toPast.isEmpty()) {
            return;
        }

        for (Booking b : toPast) {
            b.setStatus(BookingStatus.PAST);
        }

        bookingRepository.saveAll(toPast);
    }

    @Transactional
    public Booking addFeedback(Long bookingId, Long userId, BookingFeedbackRequest req) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Booking not found with id: " + bookingId
                        )
                );

        // só o renter da reserva pode dar feedback
        if (!booking.getRenter().getId().equals(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Só podes avaliar as tuas próprias reservas"
            );
        }

        // faz sentido só permitir feedback em reservas PAST
        if (booking.getStatus() != BookingStatus.PAST) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Só podes dar feedback de reservas já concluídas"
            );
        }

        Integer rating = req.getRating();
        if (rating == null || rating < 0 || rating > 5) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Rating deve ser entre 0 e 5"
            );
        }

        booking.setRating(rating);
        booking.setFeedbackComment(req.getComment());
        booking.setFeedbackCreatedAt(java.time.LocalDateTime.now());


        Booking saved = bookingRepository.save(booking);


        Equipment eq = saved.getEquipment();
        if (eq != null && rating != null) {
            eq.updateRating(java.math.BigDecimal.valueOf(rating));
            equipmentRepository.save(eq);
        }

        notificationService.notifyOwnerBookingFeedback(saved);

        return saved;
    }



}
