package com.company.employees.api;

import com.company.employees.domain.EmployeeStatus;
import com.company.employees.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/employees")
public class EmployeeController {
    private final EmployeeService service;
    public EmployeeController(EmployeeService service){this.service=service;}

    @GetMapping
    public Page<EmployeeResponse> search(@RequestParam(required=false) String q, @RequestParam(required=false) String department,
      @RequestParam(required=false) String location, @RequestParam(required=false) EmployeeStatus status,
      @RequestParam(required=false) BigDecimal minSalary, @RequestParam(required=false) BigDecimal maxSalary,
      @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate joinedFrom,
      @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate joinedTo,
      @PageableDefault(size=20, sort="lastName", direction=Sort.Direction.ASC) Pageable pageable) {
        return service.search(q,department,location,status,minSalary,maxSalary,joinedFrom,joinedTo,pageable);
    }
    @GetMapping("/{id}") public EmployeeResponse get(@PathVariable long id){return service.get(id);}
    @PostMapping @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EmployeeResponse> create(@Valid @RequestBody EmployeeRequest request){var result=service.create(request);return ResponseEntity.created(URI.create("/api/v1/employees/"+result.id())).body(result);}
    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMIN')") public EmployeeResponse update(@PathVariable long id,@Valid @RequestBody EmployeeRequest request){return service.update(id,request);}
    @PatchMapping("/{id}/status") @PreAuthorize("hasRole('ADMIN')") public EmployeeResponse status(@PathVariable long id,@Valid @RequestBody StatusUpdateRequest request){return service.updateStatus(id,request.status());}
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @PreAuthorize("hasRole('ADMIN')") public void delete(@PathVariable long id){service.delete(id);}
    @GetMapping("/metadata/departments") public List<String> departments(){return service.departments();}
    @GetMapping("/metadata/locations") public List<String> locations(){return service.locations();}
    @GetMapping("/statistics") public EmployeeSummary statistics(){return service.summary();}
}
