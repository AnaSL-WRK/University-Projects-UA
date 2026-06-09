package ua.tqs.tocanet.sportequipmentrenting.model;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.*;

import ua.tqs.tocanet.sportequipmentrenting.model.enums.District;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentCategory;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentCondition;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes de validação Bean Validation (@NotBlank, @NotNull, @DecimalMin, @Size)
 * para o agregado Equipment. Não carrega Spring (unitários puros).
 */
class EquipmentValidationTest {

    private static Validator validator;

    @BeforeAll
    static void initValidator() {
        ValidatorFactory vf = Validation.buildDefaultValidatorFactory();
        validator = vf.getValidator();
    }

    private Equipment validEquipment() {
        Equipment e = new Equipment();
        e.setName("Bola de Futebol");
        e.setDescription("Bola oficial tamanho 5");
        e.setCategory(EquipmentCategory.FOOTBALL);
        e.setHourRate(new BigDecimal("5.00"));
        e.setAvailabilityStatus(EquipmentAvailability.AVAILABLE);
        e.setCondition(EquipmentCondition.EXCELLENT);
        e.setBrand("Adidas");
        e.setModel("Pro");
        e.setSize("5");
        e.setOwnerId(1L);
        e.setDistrict(District.AVEIRO);
        return e;
    }

    /* =======================
       HAPPY PATH
       ======================= */
    @Test
    void happyPath_validEquipment_hasNoViolations() {
        Equipment e = validEquipment();
        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertTrue(v.isEmpty(), "Não deve haver violações no objeto válido");
    }

    /* =======================
       NAME (@NotBlank, @Size)
       ======================= */
    @Test
    void name_null_isViolation() {
        Equipment e = validEquipment();
        e.setName(null);

        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertFalse(v.isEmpty());
    }

    @Test
    void name_blank_isViolation() {
        Equipment e = validEquipment();
        e.setName("  ");

        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertFalse(v.isEmpty());
    }

    @Test
    void name_tooShort_isViolation() {
        Equipment e = validEquipment();
        e.setName("A"); // min = 2

        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertFalse(v.isEmpty());
    }

    @Test
    void name_minBoundaryAccepted() {
        Equipment e = validEquipment();
        e.setName("AB"); // exatamente 2

        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertTrue(v.isEmpty());
    }

    /* =======================
       DESCRIPTION (@NotBlank, @Size)
       ======================= */
    @Test
    void description_null_isViolation() {
        Equipment e = validEquipment();
        e.setDescription(null);

        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertFalse(v.isEmpty());
    }

    @Test
    void description_blank_isViolation() {
        Equipment e = validEquipment();
        e.setDescription("   ");

        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertFalse(v.isEmpty());
    }

    @Test
    void description_maxBoundaryAccepted() {
        Equipment e = validEquipment();
        // tamanho razoável (não excede 1000)
        e.setDescription("x".repeat(1000));

        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertTrue(v.isEmpty());
    }

    @Test
    void description_overMax_isViolation() {
        Equipment e = validEquipment();
        e.setDescription("x".repeat(1001));

        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertFalse(v.isEmpty());
    }

    /* =======================
       CATEGORY (@NotNull)
       ======================= */
    @Test
    void category_null_isViolation() {
        Equipment e = validEquipment();
        e.setCategory(null);

        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertFalse(v.isEmpty());
    }

    /* =======================
       HOUR RATE (@NotNull, @DecimalMin("0.01"))
       ======================= */
    @Test
    void hourRate_null_isViolation() {
        Equipment e = validEquipment();
        e.setHourRate(null);

        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertFalse(v.isEmpty());
    }

    @Test
    void hourRate_zero_isViolation() {
        Equipment e = validEquipment();
        e.setHourRate(new BigDecimal("0.00"));

        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertFalse(v.isEmpty());
    }

    @Test
    void hourRate_negative_isViolation() {
        Equipment e = validEquipment();
        e.setHourRate(new BigDecimal("-1.00"));

        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertFalse(v.isEmpty());
    }

    @Test
    void hourRate_minBoundaryAccepted() {
        Equipment e = validEquipment();
        e.setHourRate(new BigDecimal("0.01"));

        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertTrue(v.isEmpty());
    }

    /* =======================
       OWNER (@NotNull)
       ======================= */
    @Test
    void ownerId_null_isViolation() {
        Equipment e = validEquipment();
        e.setOwnerId(null);

        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertFalse(v.isEmpty());
    }

    /* =======================
       DISTRICT (@NotNull)
       ======================= */
    @Test
    void district_null_isViolation() {
        Equipment e = validEquipment();
        e.setDistrict(null);

        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertFalse(v.isEmpty());
    }

    /* =======================
       OPTIONALS (brand/model/size) podem ser null
       ======================= */
    @Test
    void optionalFields_canBeNull() {
        Equipment e = validEquipment();
        e.setBrand(null);
        e.setModel(null);
        e.setSize(null);

        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertTrue(v.isEmpty());
    }

    /* =======================
       MULTIPLE VIOLATIONS
       ======================= */
    @Test
    void multipleMissingFields_reportMultipleViolations() {
        Equipment e = new Equipment(); // praticamente tudo null

        Set<ConstraintViolation<Equipment>> v = validator.validate(e);
        assertFalse(v.isEmpty());
        // Espera várias violações: name, description, category, hourRate, ownerId, district, condition/availability se faltarem
        assertTrue(v.size() >= 6, "Deve haver várias violações quando os campos obrigatórios faltam");
    }
}
