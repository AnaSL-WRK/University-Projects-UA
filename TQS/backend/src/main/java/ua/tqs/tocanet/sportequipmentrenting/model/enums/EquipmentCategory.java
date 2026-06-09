package ua.tqs.tocanet.sportequipmentrenting.model.enums;


public enum EquipmentCategory {

    //ball sports
    FOOTBALL("Football Equipment"),
    BASKETBALL("Basketball Equipment"),
    TENNIS("Tennis Equipment"),
    BASEBALL("Baseball Equipment"),
    VOLLEYBALL("Volleyball Equipment"),
    GOLF("Golf Equipment"),
    PADDLE("Paddle Equipment"),
    
    //water sports
    SWIMMING("Swimming Equipment"),
    SURFING("Surfing Equipment"),
    
    //outdoor activities
    CAMPING("Camping Equipment"),
    HIKING("Hiking Equipment"),
    CLIMBING("Climbing Equipment"),
    
    //fitness
    GYM_EQUIPMENT("Gym Equipment"),
    YOGA("Yoga Equipment"),
    PILATES("Pilates Equipment"),
    CROSSFIT("CrossFit Equipment"),
    CARDIO("Cardio Equipment"),
    
    //cycling
    CYCLING("General Cycling Equipment"),
    ROAD_CYCLING("Road Cycling Equipment"),
    MOUNTAIN_BIKING("Mountain Biking Equipment"),
    BMX("BMX Equipment"),
    
    //combat
    BOXING("Boxing Equipment"),
    MARTIAL_ARTS("Martial Arts Equipment"),
    WRESTLING("Wrestling Equipment"),
    
    //others
    RUNNING("Running Equipment"),
    ATHLETICS("Athletics Equipment"),
    GYMNASTICS("Gymnastics Equipment"),
    DANCE("Dance Equipment"),
    SKATEBOARDING("Skateboarding Equipment"),
    OTHER("Other Sports Equipment");
    
    
    private final String displayName;
    
    EquipmentCategory(String displayName) {
        this.displayName = displayName;
    }
    
    public String getDisplayName() {
        return displayName;
    }
}