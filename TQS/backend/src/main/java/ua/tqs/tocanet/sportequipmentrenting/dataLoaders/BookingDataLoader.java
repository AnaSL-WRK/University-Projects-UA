package ua.tqs.tocanet.sportequipmentrenting.dataLoaders;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.BookingFeedbackRequest;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.CreateBookingRequest;
import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;
import ua.tqs.tocanet.sportequipmentrenting.service.BookingService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

@Component
@Order(3)
public class BookingDataLoader implements CommandLineRunner {

  private final BookingService bookingService;
  private final SPEBookingRepository bookingRepository;
  private final SPERepositoryJpa equipmentRepository;
  private final SPEUserRepository userRepository;

  @SuppressWarnings("java:S2245")
  private final Random rnd = new Random(42);

  public BookingDataLoader(BookingService bookingService,
                           SPEBookingRepository bookingRepository,
                           SPERepositoryJpa equipmentRepository,
                           SPEUserRepository userRepository) {
    this.bookingService = bookingService;
    this.bookingRepository = bookingRepository;
    this.equipmentRepository = equipmentRepository;
    this.userRepository = userRepository;
  }

  @Override
  public void run(String... args) {

    if (bookingRepository.count() > 0) return;

    List<User> renters = new ArrayList<>();
    for (User u : userRepository.findAll()) {
      if (u.isRenter()) renters.add(u);
    }
    if (renters.isEmpty()) {
      System.out.println("[BookingDataLoader] No renters found. Skipping.");
      return;
    }

    List<Equipment> available = new ArrayList<>();
    for (Equipment e : equipmentRepository.findAll()) {
      if (e.getAvailabilityStatus() == EquipmentAvailability.AVAILABLE) {
        available.add(e);
      }
    }
    if (available.isEmpty()) {
      System.out.println("[BookingDataLoader] No AVAILABLE equipment found. Skipping.");
      return;
    }

    Collections.shuffle(available, rnd);

    LocalDate today = LocalDate.now();

    int created = 0, approved = 0, rejected = 0, cancelled = 0, feedbacks = 0;

    // ----------------------------
    // 0) Ensure at least 1 PENDING booking per owner
    // ----------------------------

    List<Long> ownerIds = new ArrayList<>();
    for (Equipment e : equipmentRepository.findAll()) {
      if (e.getOwnerId() != null && !ownerIds.contains(e.getOwnerId())) {
        ownerIds.add(e.getOwnerId());
      }
    }
    Collections.sort(ownerIds);

    for (Long ownerId : ownerIds) {
      Equipment eqForOwner = null;
      for (Equipment e : available) {
        if (ownerId.equals(e.getOwnerId())) {
          eqForOwner = e;
          break;
        }
      }
      if (eqForOwner == null) continue;

      User renter = renters.get(rnd.nextInt(renters.size()));

      LocalDate start = today.plusDays(1L + rnd.nextInt(10));
      LocalDate end = start.plusDays(1L + rnd.nextInt(3));

      Booking b = safeCreateBooking(renter.getId(), eqForOwner.getId(), start, end);
      if (b != null) {
        created++;
        available.remove(eqForOwner);
      }
    }

    // ----------------------------
    // 1) FUTURE bookings (mix)
    // ----------------------------

    int futureCount = Math.min(25, available.size());
    List<Booking> createdFutureBookings = new ArrayList<>();

    for (int i = 0; i < futureCount; i++) {
      Equipment eq = available.get(i);
      User renter = renters.get(rnd.nextInt(renters.size()));

      LocalDate start = today.plusDays(2L + i * 2L);
      LocalDate end = start.plusDays(1L + rnd.nextInt(5));

      Booking b = safeCreateBooking(renter.getId(), eq.getId(), start, end);
      if (b != null) {
        created++;
        createdFutureBookings.add(b);
      }
    }

    for (Booking b : createdFutureBookings) {
      int roll = rnd.nextInt(100);
      try {
        if (roll < 60) {
          bookingService.approveBooking(b.getId(), b.getEquipment().getOwnerId());
          approved++;
        } else if (roll < 72) {
          bookingService.rejectBooking(b.getId(), b.getEquipment().getOwnerId());
          rejected++;
        } else if (roll < 85) {
          bookingService.cancelBooking(b.getId(), b.getRenter().getId());
          cancelled++;
        }
      } catch (RuntimeException ex) {
        System.out.println("[BookingDataLoader] Outcome failed for booking "
            + b.getId() + ": " + ex.getMessage());
      }
    }

    // ----------------------------
    // 2) MANY COMPLETED bookings (PAST)
    // ----------------------------

    int equipmentsToUse = Math.min(12, available.size());
    int bookingsPerEquipment = 4;

    for (int ei = 0; ei < equipmentsToUse; ei++) {
      Equipment eq = available.get(ei);

      for (int k = 0; k < bookingsPerEquipment; k++) {
        User renter = renters.get(rnd.nextInt(renters.size()));

        int slotSpanDays = 4;
        int maxSlots = 5;
        int slot = (k % maxSlots);
        int baseDaysAgo = 20 - slot * slotSpanDays;

        LocalDate start = today.minusDays(baseDaysAgo);
        int durationDays = 2 + rnd.nextInt(2);
        LocalDate end = start.plusDays(durationDays);

        LocalDate latestEnd = today.minusDays(2);
        if (end.isAfter(latestEnd)) end = latestEnd;

        if (!end.isAfter(start)) {
          start = today.minusDays(3);
          end = today.minusDays(2);
        }

        Booking b = safeCreateBooking(renter.getId(), eq.getId(), start, end);
        if (b == null) continue;

        created++;

        try {
          Booking conf = bookingService.approveBooking(
              b.getId(), b.getEquipment().getOwnerId());
          approved++;

          bookingService.updatePastBookings();

          Booking refreshed = bookingRepository.findById(conf.getId()).orElse(null);
          if (refreshed != null) {
            BookingFeedbackRequest req = new BookingFeedbackRequest();
            req.setRating(3 + rnd.nextInt(3));
            req.setComment(pickRealisticComment(req.getRating()));
            bookingService.addFeedback(
                refreshed.getId(), refreshed.getRenter().getId(), req);
            feedbacks++;
          }

        } catch (RuntimeException ex) {
          System.out.println("[BookingDataLoader] Past booking flow failed for booking "
              + b.getId() + ": " + ex.getMessage());
        }
      }
    }

    System.out.println("[BookingDataLoader] created=" + created
        + " approved=" + approved
        + " rejected=" + rejected
        + " cancelled=" + cancelled
        + " feedbacks=" + feedbacks);
  }

  private Booking safeCreateBooking(Long renterId, Long equipmentId,
                                    LocalDate start, LocalDate end) {

    CreateBookingRequest req = new CreateBookingRequest();
    req.setUserId(renterId);
    req.setEquipmentId(equipmentId);
    req.setStartDate(start.toString());
    req.setEndDate(end.toString());

    try {
      return bookingService.createBooking(req);
    } catch (RuntimeException ex) {
      System.out.println("[BookingDataLoader] Create booking skipped (equipment="
          + equipmentId + ", renter=" + renterId + "): " + ex.getMessage());
      return null;
    }
  }

  private String pickRealisticComment(int rating) {
    return switch (rating) {
      case 5 -> "Equipamento impecável, entrega rápida e muito bem cuidado. Recomendo!";
      case 4 -> "Muito bom no geral. Pequenos sinais de uso mas funcionou perfeitamente.";
      case 3 -> "Cumpre o objetivo. Podia estar um pouco melhor limpo/ajustado, mas ok.";
      default -> "Experiência razoável.";
    };
  }
}