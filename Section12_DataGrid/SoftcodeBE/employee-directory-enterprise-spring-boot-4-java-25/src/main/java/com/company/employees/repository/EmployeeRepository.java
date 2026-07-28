package com.company.employees.repository;

import com.company.employees.domain.Employee;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    @Query("select distinct e.department from Employee e order by e.department") List<String> findDepartments();
    @Query("select distinct e.location from Employee e order by e.location") List<String> findLocations();
    @Query("select coalesce(avg(e.salary), 0) from Employee e") BigDecimal averageSalary();
    @Query("select e.department, count(e) from Employee e group by e.department order by e.department") List<Object[]> countByDepartment();
    @Query("select e.location, count(e) from Employee e group by e.location order by e.location") List<Object[]> countByLocation();
    long countByStatus(com.company.employees.domain.EmployeeStatus status);
}
