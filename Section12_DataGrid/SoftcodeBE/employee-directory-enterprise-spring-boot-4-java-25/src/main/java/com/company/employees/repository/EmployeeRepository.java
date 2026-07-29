package com.company.employees.repository;

import com.company.employees.domain.Employee;
import com.company.employees.domain.EmployeeStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;

public interface EmployeeRepository
        extends JpaRepository<Employee, Long>,
                JpaSpecificationExecutor<Employee> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    @Query("""
        select distinct e.department
        from Employee e
        where e.department is not null
        order by e.department
        """)
    List<String> findDepartments();

    @Query("""
        select distinct e.location
        from Employee e
        where e.location is not null
        order by e.location
        """)
    List<String> findLocations();

    @Query("""
        select distinct e.designation
        from Employee e
        where e.designation is not null
        order by e.designation
        """)
    List<String> findDesignations();

    @Query("""
        select coalesce(avg(e.salary), 0)
        from Employee e
        """)
    BigDecimal averageSalary();

    @Query("""
        select e.department, count(e)
        from Employee e
        where e.department is not null
        group by e.department
        order by e.department
        """)
    List<Object[]> countByDepartment();

    @Query("""
        select e.location, count(e)
        from Employee e
        where e.location is not null
        group by e.location
        order by e.location
        """)
    List<Object[]> countByLocation();

    long countByStatus(EmployeeStatus status);
}