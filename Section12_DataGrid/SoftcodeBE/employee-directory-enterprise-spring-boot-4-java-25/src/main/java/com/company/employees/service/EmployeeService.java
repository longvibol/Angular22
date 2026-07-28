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
@Transactional(readOnly=true)
public class EmployeeService {
    private final EmployeeRepository repository;
    public EmployeeService(EmployeeRepository repository){this.repository=repository;}

    public Page<EmployeeResponse> search(String q, String department, String location, EmployeeStatus status,
        BigDecimal minSalary, BigDecimal maxSalary, LocalDate joinedFrom, LocalDate joinedTo, Pageable pageable) {
        if (minSalary != null && maxSalary != null && minSalary.compareTo(maxSalary) > 0) throw new BadRequestException("minSalary must not exceed maxSalary");
        if (joinedFrom != null && joinedTo != null && joinedFrom.isAfter(joinedTo)) throw new BadRequestException("joinedFrom must not be after joinedTo");
        return repository.findAll(EmployeeSpecifications.filter(q, department, location, status, minSalary, maxSalary, joinedFrom, joinedTo), pageable).map(this::toResponse);
    }
    public EmployeeResponse get(long id){return toResponse(find(id));}
    @Transactional public EmployeeResponse create(EmployeeRequest request){
        if(repository.existsByEmailIgnoreCase(request.email())) throw new ConflictException("Email already exists");
        validateManager(request.managerId(), null);
        var e=new Employee(); apply(e,request); return toResponse(repository.save(e));
    }
    @Transactional public EmployeeResponse update(long id, EmployeeRequest request){
        var e=find(id);
        if(repository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) throw new ConflictException("Email already exists");
        validateManager(request.managerId(), id); apply(e,request); return toResponse(repository.save(e));
    }
    @Transactional public EmployeeResponse updateStatus(long id, EmployeeStatus status){var e=find(id);e.setStatus(status);return toResponse(repository.save(e));}
    @Transactional public void delete(long id){repository.delete(find(id));}
    public List<String> departments(){return repository.findDepartments();}
    public List<String> locations(){return repository.findLocations();}
    public EmployeeSummary summary(){
        var dep=new LinkedHashMap<String,Long>(); repository.countByDepartment().forEach(r->dep.put((String)r[0],(Long)r[1]));
        var loc=new LinkedHashMap<String,Long>(); repository.countByLocation().forEach(r->loc.put((String)r[0],(Long)r[1]));
        return new EmployeeSummary(repository.count(), repository.countByStatus(EmployeeStatus.ACTIVE), repository.countByStatus(EmployeeStatus.ON_LEAVE),
            repository.countByStatus(EmployeeStatus.TERMINATED), repository.averageSalary(), dep, loc);
    }
    private Employee find(long id){return repository.findById(id).orElseThrow(()->new NotFoundException("Employee " + id + " was not found"));}
    private void validateManager(Long managerId, Long employeeId){
        if(managerId==null)return; if(managerId.equals(employeeId))throw new BadRequestException("An employee cannot manage themself");
        if(!repository.existsById(managerId))throw new BadRequestException("Manager " + managerId + " does not exist");
    }
    private void apply(Employee e, EmployeeRequest r){e.setFirstName(r.firstName().trim());e.setLastName(r.lastName().trim());e.setEmail(r.email().trim().toLowerCase());
        e.setPhone(trim(r.phone()));e.setDepartment(r.department().trim());e.setDesignation(r.designation().trim());e.setSalary(r.salary());e.setJoinDate(r.joinDate());
        e.setStatus(r.status());e.setLocation(r.location().trim());e.setManagerId(r.managerId());e.setAvatar(trim(r.avatar()));}
    private String trim(String v){return v==null?null:v.trim();}
    private EmployeeResponse toResponse(Employee e){return new EmployeeResponse(e.getId(),e.getVersion(),e.getFirstName(),e.getLastName(),e.getFirstName()+" "+e.getLastName(),
        e.getEmail(),e.getPhone(),e.getDepartment(),e.getDesignation(),e.getSalary(),e.getJoinDate(),e.getStatus(),e.getLocation(),e.getManagerId(),e.getAvatar(),e.getCreatedAt(),e.getUpdatedAt());}
}
