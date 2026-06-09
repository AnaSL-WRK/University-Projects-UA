package ua.tqs.tocanet.sportequipmentrenting.controller.DTO;

import java.time.LocalDateTime;

public class BookingFeedbackResponse {
     private Long id;          
    private Integer rating;
    private String comment;
    private LocalDateTime createdAt;
    private String renterName;

    public BookingFeedbackResponse(Long id,
                            Integer rating,
                            String comment,
                            LocalDateTime createdAt,
                            String renterName) {
        this.id = id;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
        this.renterName = renterName;
    }

    public Long getId() { return id; }
    public Integer getRating() { return rating; }
    public String getComment() { return comment; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getRenterName() { return renterName; }
}
