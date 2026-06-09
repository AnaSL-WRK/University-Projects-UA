package ua.tqs.tocanet.sportequipmentrenting.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import ua.tqs.tocanet.sportequipmentrenting.model.enums.District;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentCategory;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentCondition;

@Entity
@Table(name = "Equipment")
public class Equipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank @Size(min = 2, max = 60)
    @Column(name = "name")
    private String name;

    @NotBlank @Size(max = 1000)
    @Column(name = "description")
    private String description;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "category")
    private EquipmentCategory category;

    @NotNull
    @DecimalMin("0.01")
    @Column(name = "hour_rate")
    private BigDecimal hourRate;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "availability_status")
    private EquipmentAvailability availabilityStatus = EquipmentAvailability.AVAILABLE;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "condition")
    private EquipmentCondition condition = EquipmentCondition.EXCELLENT;

    @Column(name = "brand")
    @Size(max = 25)
    private String brand;

    @Column(name = "model")
    @Size(max = 40)
    private String model;

    @Column(name = "size")
    @Size(max = 15)
    private String size;

    @NotNull
    @Column(name = "owner_id")
    private Long ownerId;


    @OneToMany(mappedBy = "equipment", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortIndex ASC")
    private java.util.List<EquipmentImage> images = new java.util.ArrayList<>();

    /* ======== NOVO CAMPO USADO PARA FILTROS ======== */
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "district")
    private District district;

    /* RATING */
    private BigDecimal ratingAverage;
    private Integer ratingCount = 0;
    private Integer totalRentals = 0;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Equipment() {}

    public Equipment(
            String name,
            String description,
            EquipmentCategory category,
            BigDecimal hourRate,
            EquipmentAvailability availabilityStatus,
            EquipmentCondition condition,
            String brand,
            String model,
            String size,
            Long ownerId,
            District district
    ) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.hourRate = hourRate;
        this.availabilityStatus = availabilityStatus;
        this.condition = condition;
        this.brand = brand;
        this.model = model;
        this.size = size;
        this.ownerId = ownerId;
        this.district = district;
    }

    public Equipment(
            String name,
            String description,
            EquipmentCategory category,
            BigDecimal hourRate,
            String brand,
            String model,
            String size,
            Long ownerId,
            District district
    ) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.hourRate = hourRate;
        this.brand = brand;
        this.model = model;
        this.size = size;
        this.ownerId = ownerId;
        this.district = district;
    }

    

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public void updateRating(BigDecimal newRating) {
        if (ratingCount == 0) {
            ratingAverage = newRating;
            ratingCount = 1;
        } else {
            BigDecimal total = ratingAverage.multiply(BigDecimal.valueOf(ratingCount));
            total = total.add(newRating);
            ratingCount++;
            ratingAverage = total.divide(BigDecimal.valueOf(ratingCount), 2, RoundingMode.HALF_UP);
        }
    }

    public void incrementRentalCount() { this.totalRentals++; }

    /* GETTERS / SETTERS */

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public EquipmentCategory getCategory() { return category; }
    public void setCategory(EquipmentCategory category) { this.category = category; }

    public BigDecimal getHourRate() { return hourRate; }
    public void setHourRate(BigDecimal hourRate) { this.hourRate = hourRate; }

    public EquipmentAvailability getAvailabilityStatus() { return availabilityStatus; }
    public void setAvailabilityStatus(EquipmentAvailability availabilityStatus) { this.availabilityStatus = availabilityStatus; }

    public EquipmentCondition getCondition() { return condition; }
    public void setCondition(EquipmentCondition condition) { this.condition = condition; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }

    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }

    public District getDistrict() { return district; }
    public void setDistrict(District district) { this.district = district; }

    public java.util.List<EquipmentImage> getImages() {return images;}
    public void addImage(EquipmentImage img) { images.add(img); img.setEquipment(this);}
    public void removeImage(EquipmentImage img) {images.remove(img); img.setEquipment(null);}

    public BigDecimal getRatingAverage() { return ratingAverage; }
    public void setRatingAverage(BigDecimal ratingAverage) { this.ratingAverage = ratingAverage; }

    public Integer getRatingCount() { return ratingCount; }
    public void setRatingCount(Integer ratingCount) { this.ratingCount = ratingCount; }

    public Integer getTotalRentals() { return totalRentals; }
    public void setTotalRentals(Integer totalRentals) { this.totalRentals = totalRentals; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
