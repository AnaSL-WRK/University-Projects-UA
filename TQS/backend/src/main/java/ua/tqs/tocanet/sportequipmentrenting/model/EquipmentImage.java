package ua.tqs.tocanet.sportequipmentrenting.model;


import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;


@Entity
@Table(name = "Equipment_images")
public class EquipmentImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    //URL or relative path
    @NotBlank
    @Column(name="image_url", length = 2048, nullable = false)
    private String imageUrl;

    //cover image
    @Column(name = "is_cover")
    private boolean cover;

    //order
    @Column(name = "sort_index")
    private Integer sortIndex;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipment_id", nullable = false)
    @JsonIgnore 
    private Equipment equipment;


    // getters / setters
    public Long getId() { return id; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public boolean isCover() { return cover; }
    public void setCover(boolean cover) { this.cover = cover; }

    public Integer getSortIndex() { return sortIndex; }
    public void setSortIndex(Integer sortIndex) { this.sortIndex = sortIndex; }

    public Equipment getEquipment() { return equipment; }
    public void setEquipment(Equipment equipment) { this.equipment = equipment; }
}