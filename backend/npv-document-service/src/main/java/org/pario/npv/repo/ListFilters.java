package org.pario.npv.repo;

import org.springframework.data.jpa.domain.Specification;
import java.util.Locale;

/** Database predicates applied before pagination and count queries. */
public final class ListFilters {
    private ListFilters() {}
    public static <T> Specification<T> text(String query, String... fields) {
        return (root, criteria, cb) -> {
            if (query == null || query.isBlank()) return cb.conjunction();
            String escaped = query.trim().toLowerCase(Locale.ROOT)
                    .replace("!", "!!").replace("%", "!%").replace("_", "!_");
            return cb.or(java.util.Arrays.stream(fields)
                    .map(field -> cb.like(cb.lower(root.get(field)), "%" + escaped + "%", '!'))
                    .toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    }
    public static <T> Specification<T> equal(String field, Object value) {
        return (root, criteria, cb) -> value == null ? cb.conjunction() : cb.equal(root.get(field), value);
    }
}
