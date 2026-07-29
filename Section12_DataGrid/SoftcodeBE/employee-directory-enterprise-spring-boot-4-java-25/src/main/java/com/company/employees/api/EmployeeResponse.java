package com.company.employees.api;

import com.company.employees.domain.EmployeeStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record EmployeeResponse(Long id, long version, String firstName, String lastName, String fullName, String email,
		String phone, String department, String designation, BigDecimal salary, LocalDate joinDate,
		EmployeeStatus status, String location, Long managerId, String avatar, Instant createdAt, Instant updatedAt) {
}
