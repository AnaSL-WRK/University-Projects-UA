package ua.tqs.tocanet.sportequipmentrenting.model;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import ua.tqs.tocanet.sportequipmentrenting.model.enums.District;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentCategory;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentCondition;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertTrue;

class EquipmentValidationEdgeCasesTest {

    private static Validator validator;

    @BeforeAll
    static void initValidator() {
        ValidatorFactory vf = Validation.buildDefaultValidatorFactory();
        validator = vf.getValidator();
    }

    private Equipment base() {
        Equipment e = new Equipment();
        e.setName("AB"); // limite inferior válido
        e.setDescription("Ok");
        e.setCategory(EquipmentCategory.FOOTBALL);
        e.setHourRate(new BigDecimal("0.01")); // limite inferior válido
        e.setAvailabilityStatus(EquipmentAvailability.AVAILABLE);
        e.setCondition(EquipmentCondition.EXCELLENT);
        e.setOwnerId(1L);
        e.setDistrict(District.BRAGA);
        return e;
    }

    @Test
    void boundariesAccepted_minimalValidPayload() {
        Equipment e = base();
        assertTrue(validator.validate(e).isEmpty());
    }
}
