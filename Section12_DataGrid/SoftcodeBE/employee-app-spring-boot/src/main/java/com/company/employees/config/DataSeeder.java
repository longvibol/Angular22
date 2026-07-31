package com.company.employees.config;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import com.company.employees.api.EmployeeRequest;
import com.company.employees.domain.EmployeeStatus;
import com.company.employees.repository.EmployeeRepository;
import com.company.employees.service.EmployeeService;

import tools.jackson.databind.ObjectMapper;

@Component
public class DataSeeder implements ApplicationRunner {
	private final EmployeeRepository repository;
	private final EmployeeService service;
	private final ObjectMapper mapper;
	private final Resource resource;
	private final boolean enabled;

	public DataSeeder(EmployeeRepository repository, EmployeeService service, ObjectMapper mapper,
			@Value("classpath:seed/employees.json") Resource resource,
			@Value("${app.seed.enabled:true}") boolean enabled) {
		this.repository = repository;
		this.service = service;
		this.mapper = mapper;
		this.resource = resource;
		this.enabled = enabled;
	}

	@Override
	public void run(ApplicationArguments args) throws Exception {
		if (!enabled || repository.count() > 0)
			return;
		var rows = mapper.readValue(resource.getInputStream(), SeedEmployee[].class);
		// Insert managers and all records without enforcing manager ordering; DB keeps
		// manager_id as a logical reference.
		for (var r : rows)
			service.create(new EmployeeRequest(r.firstName, r.lastName, r.email, r.phone, r.department, r.designation,
					r.salary, r.joinDate, r.status, r.location, null, r.avatar));
		// Manager relationships are restored after all IDs exist.
		for (var r : rows)
			if (r.managerId != null) {
				var existing = repository.findById(r.id).orElseThrow();
				existing.setManagerId(r.managerId);
				repository.save(existing);
			}
	}

	private static class SeedEmployee {
		public Long id;
		public String firstName, lastName, email, phone, department, designation, location, avatar;
		public BigDecimal salary;
		public LocalDate joinDate;
		public EmployeeStatus status;
		public Long managerId;
	}
}
