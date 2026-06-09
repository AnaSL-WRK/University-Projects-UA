package ua.tqs.tocanet.sportequipmentrenting.model.enums;

public enum EquipmentCondition {

    EXCELLENT("Like new, minimal signs of use"),
    GOOD("Normal wear and tear, fully functional"),
    FAIR("Shows wear, but works properly"),
    NEEDS_MAINTENANCE("Requires minor maintenance");
    
    private final String description;
    
    EquipmentCondition(String description) {
        this.description = description;
    }
    
    public String getDescription() {
        return description;
    }
}

