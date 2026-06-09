package ua.tqs.tocanet.sportequipmentrenting.controller.DTO;

import ua.tqs.tocanet.sportequipmentrenting.model.Booking;

public class BookingResponse {
    
    private Long id;
    private Long equipmentId;
    private Long userId;
    private String startDate;
    private String endDate;
    private String status;

    public BookingResponse(Booking booking) {
        this.id = booking.getId();
        this.equipmentId = booking.getEquipment().getId();
        this.userId = booking.getRenter().getId();
        this.startDate = booking.getStartDate().toString();
        this.endDate = booking.getEndDate().toString();
        this.status = booking.getStatus().name();
    }

    public Long getId() { return id; }
    public Long getEquipmentId() { return equipmentId; }
    public Long getUserId() { return userId; }
    public String getStartDate() { return startDate; }
    public String getEndDate() { return endDate; }
    public String getStatus() { return status; }
}
