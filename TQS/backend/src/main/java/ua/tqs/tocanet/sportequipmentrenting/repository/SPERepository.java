package ua.tqs.tocanet.sportequipmentrenting.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.District;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentCategory;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Repository
public class SPERepository {

    @PersistenceContext
    private EntityManager entityManager;

    public List<Equipment> filterEquipment(
            String search,
            EquipmentCategory category,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            District district,
            String matchLogic
    ) {
        boolean isOR = matchLogic != null && matchLogic.equalsIgnoreCase("OR");
        String logic = isOR ? " OR " : " AND ";

        StringBuilder jpql = new StringBuilder("SELECT e FROM Equipment e");
        List<String> conditions = new ArrayList<>();
        List<Object> params = new ArrayList<>();

        // SEARCH
        if (search != null && !search.isBlank()) {
            conditions.add("(LOWER(e.name) LIKE LOWER(?" + (params.size() + 1) +
                    ") OR LOWER(e.description) LIKE LOWER(?" + (params.size() + 2) + "))");
            params.add("%" + search + "%");
            params.add("%" + search + "%");
        }

        // CATEGORY
        if (category != null) {
            conditions.add("e.category = ?" + (params.size() + 1));
            params.add(category);
        }

        // MIN PRICE
        if (minPrice != null) {
            conditions.add("e.hourRate >= ?" + (params.size() + 1));
            params.add(minPrice);
        }

        // MAX PRICE
        if (maxPrice != null) {
            conditions.add("e.hourRate <= ?" + (params.size() + 1));
            params.add(maxPrice);
        }

        // DISTRICT (NEW)
        if (district != null) {
            conditions.add("e.district = ?" + (params.size() + 1));
            params.add(district);
        }

        // BUILD JPQL
        if (!conditions.isEmpty()) {
            jpql.append(" WHERE (")
                .append(String.join(logic, conditions))
                .append(")");
        }

        TypedQuery<Equipment> query = entityManager.createQuery(jpql.toString(), Equipment.class);

        int idx = 1;
        for (Object p : params) {
            query.setParameter(idx++, p);
        }

        return query.getResultList();
    }
}
