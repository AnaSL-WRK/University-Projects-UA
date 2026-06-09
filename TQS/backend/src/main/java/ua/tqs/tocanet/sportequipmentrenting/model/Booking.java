package ua.tqs.tocanet.sportequipmentrenting.model;


import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Item being booked
    @ManyToOne(optional = false)
    @JoinColumn(name = "equipment_id")
    private Equipment equipment;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private User renter;

    @NotNull
    @Column(name = "start_date")
    private LocalDate startDate;

    @NotNull
    @Column(name = "end_date")
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private BookingStatus status = BookingStatus.PENDING;

    @Min(0)
    @Max(5)
    @Column(name = "rating")
    private Integer rating;

    @Size(max = 1000)
    @Column(name = "feedback_comment")
    private String feedbackComment;

    @Column(name = "feedback_created_at")
    private LocalDateTime feedbackCreatedAt;

    @OneToMany(
    mappedBy = "booking",
    cascade = CascadeType.ALL,
    orphanRemoval = true
    )
    private List<Notification> notifications = new ArrayList<>();


    //getters and setters
    public Long getId() {return id;}
    public void setId(Long id) {this.id = id;}
    public Equipment getEquipment() {return equipment;}
    public void setEquipment(Equipment equipment) {this.equipment = equipment;}
    public LocalDate getStartDate() {return startDate;}
    public void setStartDate(LocalDate startDate) {this.startDate = startDate;}
    public LocalDate getEndDate() {return endDate;}
    public void setEndDate(LocalDate endDate) {this.endDate = endDate;}
    public BookingStatus getStatus() {return status;}
    public void setStatus(BookingStatus status) {this.status = status;}

    public Integer getRating() { return rating; }
    public void setRating(Integer rating) { this.rating = rating; }

    public String getFeedbackComment() { return feedbackComment; }
    public void setFeedbackComment(String feedbackComment) { this.feedbackComment = feedbackComment; }

    public LocalDateTime getFeedbackCreatedAt() { return feedbackCreatedAt; }
    public void setFeedbackCreatedAt(LocalDateTime feedbackCreatedAt) { this.feedbackCreatedAt = feedbackCreatedAt; }

    public User getRenter() {return renter;}
    public void setRenter(User renter) {this.renter = renter;}
}