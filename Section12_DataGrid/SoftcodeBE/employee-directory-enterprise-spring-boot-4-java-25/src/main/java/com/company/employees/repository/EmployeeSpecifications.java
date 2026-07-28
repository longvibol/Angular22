package com.company.employees.repository;

import com.company.employees.domain.Employee;
import com.company.employees.domain.EmployeeStatus;
import org.springframework.data.jpa.domain.Specification;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class EmployeeSpecifications {
    private EmployeeSpecifications() {}
    public static Specification<Employee> filter(String q, String department, String location, EmployeeStatus status,
            BigDecimal minSalary, BigDecimal maxSalary, LocalDate joinedFrom, LocalDate joinedTo) {
        return (root, query, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            if (q != null && !q.isBlank()) {
                var term = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(cb.like(cb.lower(root.get("firstName")), term), cb.like(cb.lower(root.get("lastName")), term),
                    cb.like(cb.lower(root.get("email")), term), cb.like(cb.lower(root.get("designation")), term)));
            }
            if (department != null && !department.isBlank()) predicates.add(cb.equal(cb.lower(root.get("department")), department.trim().toLowerCase()));
            if (location != null && !location.isBlank()) predicates.add(cb.equal(cb.lower(root.get("location")), location.trim().toLowerCase()));
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (minSalary != null) predicates.add(cb.greaterThanOrEqualTo(root.get("salary"), minSalary));
            if (maxSalary != null) predicates.add(cb.lessThanOrEqualTo(root.get("salary"), maxSalary));
            if (joinedFrom != null) predicates.add(cb.greaterThanOrEqualTo(root.get("joinDate"), joinedFrom));
            if (joinedTo != null) predicates.add(cb.lessThanOrEqualTo(root.get("joinDate"), joinedTo));
            return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    }
}
