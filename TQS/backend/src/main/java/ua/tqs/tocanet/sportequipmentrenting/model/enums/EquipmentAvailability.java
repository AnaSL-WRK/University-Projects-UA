package ua.tqs.tocanet.sportequipmentrenting.model.enums;

public enum EquipmentAvailability {

    AVAILABLE("Available for rent"),
    RENTED("Currently rented"),
    RESERVED("Reserved for upcoming rental"),
    MAINTENANCE("Under maintenance"),
    UNAVAILABLE("Temporarily unavailable"),
    RETIRED("No longer available for rent");
    
    private final String description;
    
    EquipmentAvailability(String description) {
        this.description = description;
    }
    
    public String getDescription() {
        return description;
    }
}