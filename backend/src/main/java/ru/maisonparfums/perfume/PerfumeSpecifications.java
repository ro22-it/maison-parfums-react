package ru.maisonparfums.perfume;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;
import ru.maisonparfums.inventory.Batch;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class PerfumeSpecifications {

    private PerfumeSpecifications() {
    }

    public static Specification<Perfume> byFilter(String query, String brand, Perfume.Gender gender,
                                                  String family, Boolean available) {
        return (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                String like = "%" + query.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), like),
                        cb.like(cb.lower(root.get("brand")), like)));
            }
            if (brand != null && !brand.isBlank()) {
                predicates.add(cb.equal(root.get("brand"), brand));
            }
            if (gender != null) {
                predicates.add(cb.equal(root.get("gender"), gender));
            }
            if (family != null && !family.isBlank()) {
                predicates.add(cb.equal(root.get("family"), family));
            }
            if (Boolean.TRUE.equals(available)) {
                // Только ароматы с живым (не просроченным) доступным остатком.
                Subquery<Long> subquery = cq.subquery(Long.class);
                Root<Batch> batch = subquery.from(Batch.class);
                subquery.select(cb.literal(1L)).where(
                        cb.equal(batch.get("perfumeId"), root.get("id")),
                        cb.greaterThan(batch.get("quantityAvailable"), 0),
                        cb.greaterThanOrEqualTo(batch.get("expiresAt"), LocalDate.now()));
                predicates.add(cb.exists(subquery));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
