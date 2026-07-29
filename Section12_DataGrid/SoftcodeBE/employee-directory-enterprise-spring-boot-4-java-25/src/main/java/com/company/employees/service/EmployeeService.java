package com.company.employees.service;

import com.company.employees.api.*;
import com.company.employees.domain.*;
import com.company.employees.repository.*;
import com.company.employees.support.*;

import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class EmployeeService {

    private final EmployeeRepository repository;

    public EmployeeService(EmployeeRepository repository) {
        this.repository = repository;
    }

    public Page<EmployeeResponse> search(
            String q,
            String department,
            String location,
            EmployeeStatus status,
            BigDecimal minSalary,
            BigDecimal maxSalary,
            LocalDate joinedFrom,
            LocalDate joinedTo,
            Pageable pageable) {

        if (minSalary != null && maxSalary != null
                && minSalary.compareTo(maxSalary) > 0) {
            throw new BadRequestException("minSalary must not exceed maxSalary");
        }

        if (joinedFrom != null && joinedTo != null
                && joinedFrom.isAfter(joinedTo)) {
            throw new BadRequestException("joinedFrom must not be after joinedTo");
        }

        return repository.findAll(
                EmployeeSpecifications.filter(
                        q,
                        department,
                        location,
                        status,
                        minSalary,
                        maxSalary,
                        joinedFrom,
                        joinedTo),
                pageable)
                .map(this::toResponse);
    }

    public EmployeeResponse get(long id) {
        return toResponse(find(id));
    }

    @Transactional
    public EmployeeResponse create(EmployeeRequest request) {

        if (repository.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException("Email already exists");
        }

        validateManager(request.managerId(), null);

        Employee employee = new Employee();
        apply(employee, request);

        return toResponse(repository.save(employee));
    }

    @Transactional
    public EmployeeResponse update(long id, EmployeeRequest request) {

        Employee employee = find(id);

        if (repository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) {
            throw new ConflictException("Email already exists");
        }

        validateManager(request.managerId(), id);

        apply(employee, request);

        return toResponse(repository.save(employee));
    }

    @Transactional
    public EmployeeResponse updateStatus(long id, EmployeeStatus status) {

        Employee employee = find(id);
        employee.setStatus(status);

        return toResponse(repository.save(employee));
    }

    @Transactional
    public void delete(long id) {
        repository.delete(find(id));
    }

    /**
     * Bulk delete (Express DELETE /employees)
     */
    @Transactional
    public int deleteAllByIds(List<Long> ids) {

        int deleted = 0;

        for (Long id : ids) {
            if (repository.existsById(id)) {
                repository.deleteById(id);
                deleted++;
            }
        }

        return deleted;
    }

    public List<String> departments() {
        return repository.findDepartments();
    }

    public List<String> locations() {
        return repository.findLocations();
    }

    /**
     * Express GET /designations
     */
    public List<String> designations() {
        return repository.findDesignations();
    }

    /**
     * Express GET /employees/export
     */
    public List<EmployeeResponse> export(
            String q,
            String department,
            String location,
            EmployeeStatus status,
            BigDecimal minSalary,
            BigDecimal maxSalary,
            LocalDate joinedFrom,
            LocalDate joinedTo,
            Sort sort) {

        Pageable pageable = Pageable.unpaged(sort);

        return repository.findAll(
                EmployeeSpecifications.filter(
                        q,
                        department,
                        location,
                        status,
                        minSalary,
                        maxSalary,
                        joinedFrom,
                        joinedTo),
                pageable)
                .map(this::toResponse)
                .getContent();
    }

    public EmployeeSummary summary() {

        LinkedHashMap<String, Long> departmentMap = new LinkedHashMap<>();
        repository.countByDepartment()
                .forEach(r -> departmentMap.put((String) r[0], (Long) r[1]));

        LinkedHashMap<String, Long> locationMap = new LinkedHashMap<>();
        repository.countByLocation()
                .forEach(r -> locationMap.put((String) r[0], (Long) r[1]));

        return new EmployeeSummary(
                repository.count(),
                repository.countByStatus(EmployeeStatus.ACTIVE),
                repository.countByStatus(EmployeeStatus.ON_LEAVE),
                repository.countByStatus(EmployeeStatus.TERMINATED),
                repository.averageSalary(),
                departmentMap,
                locationMap);
    }

    private Employee find(long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException("Employee " + id + " was not found"));
    }

    private void validateManager(Long managerId, Long employeeId) {

        if (managerId == null) {
            return;
        }

        if (managerId.equals(employeeId)) {
            throw new BadRequestException("An employee cannot manage themself");
        }

        if (!repository.existsById(managerId)) {
            throw new BadRequestException(
                    "Manager " + managerId + " does not exist");
        }
    }

    private void apply(Employee employee, EmployeeRequest request) {

        employee.setFirstName(request.firstName().trim());
        employee.setLastName(request.lastName().trim());
        employee.setEmail(request.email().trim().toLowerCase());
        employee.setPhone(trim(request.phone()));
        employee.setDepartment(request.department().trim());
        employee.setDesignation(request.designation().trim());
        employee.setSalary(request.salary());
        employee.setJoinDate(request.joinDate());
        employee.setStatus(request.status());
        employee.setLocation(request.location().trim());
        employee.setManagerId(request.managerId());
        employee.setAvatar(trim(request.avatar()));
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private EmployeeResponse toResponse(Employee employee) {

        return new EmployeeResponse(
                employee.getId(),
                employee.getVersion(),
                employee.getFirstName(),
                employee.getLastName(),
                employee.getFirstName() + " " + employee.getLastName(),
                employee.getEmail(),
                employee.getPhone(),
                employee.getDepartment(),
                employee.getDesignation(),
                employee.getSalary(),
                employee.getJoinDate(),
                employee.getStatus(),
                employee.getLocation(),
                employee.getManagerId(),
                employee.getAvatar(),
                employee.getCreatedAt(),
                employee.getUpdatedAt());
    }
}