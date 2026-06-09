package ua.tqs.tocanet.sportequipmentrenting.dataLoaders;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.ConfirmPaymentRequest;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.CreatePaymentRequest;
import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Payment;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.PaymentStatus;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEPaymentRepository;
import ua.tqs.tocanet.sportequipmentrenting.service.PaymentService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Random;
import java.util.UUID;

@Component
@Order(4) 
public class PaymentDataLoader implements CommandLineRunner {

  private final PaymentService paymentService;
  private final SPEBookingRepository bookingRepository;
  private final SPEPaymentRepository paymentRepository;

  private final Random rnd = new Random(42);

  //SEED_WITH_STRIPE=true
  private final boolean seedWithStripe =
      "true".equalsIgnoreCase(System.getenv("SEED_WITH_STRIPE"));

  public PaymentDataLoader(PaymentService paymentService,
                           SPEBookingRepository bookingRepository,
                           SPEPaymentRepository paymentRepository) {
    this.paymentService = paymentService;
    this.bookingRepository = bookingRepository;
    this.paymentRepository = paymentRepository;
  }

  @Override
  public void run(String... args) {

    List<Booking> allBookings = bookingRepository.findAll();
    if (allBookings.isEmpty()) {
      System.out.println("[PaymentDataLoader] No bookings found. Skipping.");
      return;
    }

    int created = 0;
    int confirmedViaFlow = 0;
    int createdForConfirmedOrPast = 0;

    for (Booking b : allBookings) {

      if (hasAnyPaymentForBooking(b.getId())) continue;

      BookingStatus st = b.getStatus();

      //only generate payments for PENDING / CONFIRMED / PAST
      if (!(st == BookingStatus.PENDING || st == BookingStatus.CONFIRMED || st == BookingStatus.PAST)) {
        continue;
      }

      long amountCents = computeAmountCentsFromDates(
          b.getEquipment() != null ? b.getEquipment().getHourRate() : null,
          b.getStartDate(),
          b.getEndDate()
      );

      try {
        if (st == BookingStatus.PENDING) {
          if (seedWithStripe) {
            CreatePaymentRequest req = new CreatePaymentRequest();
            req.setBookingId(b.getId());
            req.setAmountCents(amountCents);
            req.setCurrency("eur");

            paymentService.createPaymentIntent(req);
            created++;


            Payment p = paymentRepository.findAll().stream()
                .filter(x -> x.getBooking() != null && b.getId().equals(x.getBooking().getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Payment row not found after createPaymentIntent"));

            ConfirmPaymentRequest conf = new ConfirmPaymentRequest();
            conf.setBookingId(b.getId());
            conf.setAmountCents(amountCents);
            conf.setCurrency("eur");
            conf.setPaymentIntentId(p.getStripePaymentIntentId());

            paymentService.confirmPayment(conf);
            confirmedViaFlow++;

          } else {
            Payment p = new Payment();
            p.setBooking(b);
            p.setAmountCents(amountCents);
            p.setCurrency("eur");
            p.setStripePaymentIntentId("seed_pi_" + UUID.randomUUID());
            p.setStatus(PaymentStatus.SUCCESS);
            paymentRepository.save(p);
            created++;

            b.setStatus(BookingStatus.CONFIRMED);
            bookingRepository.save(b);
            confirmedViaFlow++;
          }

        } else {
          Payment p = new Payment();
          p.setBooking(b);
          p.setAmountCents(amountCents);
          p.setCurrency("eur");
          p.setStripePaymentIntentId("seed_pi_" + UUID.randomUUID());
          p.setStatus(PaymentStatus.SUCCESS);
          paymentRepository.save(p);
          created++;
          createdForConfirmedOrPast++;
        }

      } catch (Exception ex) {
        System.out.println("[PaymentDataLoader] Skipped booking " + b.getId() + ": " + ex.getMessage());
      }
    }

    System.out.println("[PaymentDataLoader] created=" + created
        + " confirmedFromPending=" + confirmedViaFlow
        + " successForConfirmedOrPast=" + createdForConfirmedOrPast
        + " (seedWithStripe=" + seedWithStripe + ")");
  }

  private boolean hasAnyPaymentForBooking(Long bookingId) {
    return paymentRepository.findAll().stream()
        .anyMatch(p -> p.getBooking() != null && bookingId.equals(p.getBooking().getId()));
  }


  private long computeAmountCentsFromDates(BigDecimal hourRate, LocalDate start, LocalDate end) {
    if (start == null || end == null) return 100;

    long daysInclusive = ChronoUnit.DAYS.between(start, end) + 1;
    if (daysInclusive < 1) daysInclusive = 1;

    BigDecimal total;
    if (hourRate == null) {
      total = BigDecimal.valueOf(10.00);
    } else {
      BigDecimal hours = BigDecimal.valueOf(daysInclusive * 24L);
      total = hourRate.multiply(hours);
    }

    BigDecimal factor = BigDecimal.valueOf(0.90 + (0.20 * rnd.nextDouble()));
    total = total.multiply(factor);

    long cents = total.multiply(BigDecimal.valueOf(100)).longValue();
    return Math.max(100, cents);
  }
}
