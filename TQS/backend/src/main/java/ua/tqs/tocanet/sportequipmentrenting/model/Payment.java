package ua.tqs.tocanet.sportequipmentrenting.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.PaymentStatus;


@Entity
@Table(name = "payments")
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "stripe_payment_intent_id", unique = true)
    private String stripePaymentIntentId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    @Column(name = "amount_cents")
    private Long amountCents;

    @Column(name = "currency")
    private String currency = "eur";

    @Enumerated
    @Column(name = "status")
    private PaymentStatus status = PaymentStatus.PENDING; 

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    //getters and setters
    public Long getId() {return id;}
    public void setId(Long id) {this.id = id;}
    public String getStripePaymentIntentId() {return stripePaymentIntentId;}
    public void setStripePaymentIntentId(String stripePaymentIntentId) {this.stripePaymentIntentId = stripePaymentIntentId;}
    public Booking getBooking() {return booking;}
    public void setBooking(Booking booking) {this.booking = booking;}
    public Long getAmountCents() {return amountCents;}
    public void setAmountCents(Long amountCents) {this.amountCents = amountCents;}
    public String getCurrency() {return currency;}
    public void setCurrency(String currency) {this.currency = currency;}
    public PaymentStatus getStatus() {return status;}
    public void setStatus(PaymentStatus status) {this.status = status;}
    public LocalDateTime getCreatedAt() {return createdAt;}
    public void setCreatedAt(LocalDateTime createdAt) {this.createdAt = createdAt;}
}
