package ua.tqs.tocanet.sportequipmentrenting.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Service;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.District;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentCategory;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class EquipmentService {

    @PersistenceContext
    private EntityManager em;

    public List<Equipment> filterEquipment(
            String search,
            EquipmentCategory category,
            District district,
            BigDecimal maxPrice,
            String match
    ) {
        boolean isOr = match != null && match.equalsIgnoreCase("OR");

        StringBuilder jpql = new StringBuilder("SELECT e FROM Equipment e");
        List<String> conditions = new ArrayList<>();

        if (search != null && !search.isBlank()) {
            conditions.add("(LOWER(e.name) LIKE LOWER(:search) OR LOWER(e.description) LIKE LOWER(:search))");
        }

        if (category != null) {
            conditions.add("e.category = :category");
        }

        if (district != null) {
            conditions.add("e.district = :district");
        }

        if (maxPrice != null) {
            conditions.add("e.hourRate <= :maxPrice");
        }

        // ---------- MODO AND ----------
        if (!isOr) {
            if (!conditions.isEmpty()) {
                jpql.append(" WHERE ").append(String.join(" AND ", conditions));
            }
        }

        // ---------- MODO OR ----------
        else {
            if (!conditions.isEmpty()) {
                jpql.append(" WHERE (")
                        .append(String.join(" OR ", conditions))
                        .append(")");
            }
        }

        TypedQuery<Equipment> q = em.createQuery(jpql.toString(), Equipment.class);

        if (search != null && !search.isBlank()) q.setParameter("search", "%" + search + "%");
        if (category != null) q.setParameter("category", category);
        if (district != null) q.setParameter("district", district);
        if (maxPrice != null) q.setParameter("maxPrice", maxPrice);

        return q.getResultList();
    }
}
