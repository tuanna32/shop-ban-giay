package com.shoestore.specification;

import com.shoestore.entity.Order;
import com.shoestore.enums.OrderStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class OrderSpecification {

    private OrderSpecification() {
    }

    public static Specification<Order> filterBy(String keyword, OrderStatus status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isFalse(root.get("isDeleted")));

            if (StringUtils.hasText(keyword)) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                Predicate codeLike = cb.like(cb.lower(root.get("orderCode")), pattern);
                Predicate nameLike = cb.like(cb.lower(root.get("customerName")), pattern);
                Predicate phoneLike = cb.like(cb.lower(root.get("customerPhone")), pattern);
                predicates.add(cb.or(codeLike, nameLike, phoneLike));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
