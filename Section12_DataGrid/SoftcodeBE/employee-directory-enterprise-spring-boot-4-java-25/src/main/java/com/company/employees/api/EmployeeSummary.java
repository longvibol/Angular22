package com.company.employees.api;

import java.math.BigDecimal;
import java.util.Map;

public record EmployeeSummary(long totalEmployees, long activeEmployees, long onLeaveEmployees,
		long terminatedEmployees, BigDecimal averageSalary, Map<String, Long> byDepartment,
		Map<String, Long> byLocation) {
}
