package ua.tqs.tocanet.sportequipmentrenting.controller;

import org.springframework.web.bind.annotation.*;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.District;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentCategory;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentCondition;

import java.util.Arrays;
import java.util.List;
import java.util.Map;


@RestController
@RequestMapping("/enums")
public class EnumsController {
    
    @GetMapping("/districts")
    public District[] getDistricts() {
        return District.values();
    }

    @GetMapping("/categories")
    public List<Map<String, String>> getCategories() {
        return Arrays.stream(EquipmentCategory.values())
                .map(cat -> Map.of(
                        "code", cat.name(),
                        "label", cat.getDisplayName()
                ))
                .toList();
    }

    @GetMapping("/availability")
    public List<Map<String, String>> getAvailabilityStatuses() {
        return Arrays.stream(EquipmentAvailability.values())
                .map(a -> Map.of(
                        "code", a.name(),              
                        "label", a.getDescription()   
                ))
                .toList();
    }

    @GetMapping("/conditions")
    public List<Map<String, String>> getConditions() {
        return Arrays.stream(EquipmentCondition.values())
                .map(c -> Map.of(
                        "code", c.name(),              
                        "label", c.getDescription()    
                ))
                .toList();
    }
}