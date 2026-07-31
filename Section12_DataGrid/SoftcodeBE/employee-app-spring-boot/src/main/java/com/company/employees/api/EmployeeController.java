package com.company.employees.api;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.company.employees.domain.EmployeeStatus;
import com.company.employees.service.EmployeeService;

import jakarta.validation.Valid;

@RestController
@RequestMapping
public class EmployeeController {

    private final EmployeeService service;

    public EmployeeController(EmployeeService service) {
        this.service = service;
    }

    /*
     * GET /employees
     *
     * Examples:
     * /employees?q=john
     * /employees?department=Engineering
     * /employees?_page=1&_limit=10
     * /employees?_sort=department,salary&_order=asc,desc
     */
    @GetMapping("/employees")
    @PreAuthorize("hasAnyRole('EMPLOYEE_ADMIN', 'EMPLOYEE_USER')")
    public ResponseEntity<?> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) EmployeeStatus status,

            @RequestParam(required = false) BigDecimal salaryMin,
            @RequestParam(required = false) BigDecimal salaryMax,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate joinDateFrom,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate joinDateTo,

            @RequestParam(name = "_page", required = false)
            Integer page,

            @RequestParam(name = "_limit", defaultValue = "10")
            Integer limit,

            @RequestParam(name = "_sort", required = false)
            String sortFields,

            @RequestParam(name = "_order", required = false)
            String sortOrders
    ) {
        Sort sort = buildSort(sortFields, sortOrders);

        /*
         * Express _page starts from 1.
         * Spring PageRequest starts from 0.
         */
        int springPage = page == null ? 0 : Math.max(page - 1, 0);
        int pageSize = Math.max(limit, 1);

        Pageable pageable = PageRequest.of(springPage, pageSize, sort);

        Page<EmployeeResponse> result = service.search(
                q,
                department,
                location,
                status,
                salaryMin,
                salaryMax,
                joinDateFrom,
                joinDateTo,
                pageable
        );

        HttpHeaders headers = new HttpHeaders();
        headers.add("X-Total-Count", String.valueOf(result.getTotalElements()));
        headers.add("Access-Control-Expose-Headers", "X-Total-Count");

        /*
         * Express returns all employees when _page is absent.
         */
        if (page == null) {
            Pageable unpagedRequest = Pageable.unpaged(sort);

            Page<EmployeeResponse> allResults = service.search(
                    q,
                    department,
                    location,
                    status,
                    salaryMin,
                    salaryMax,
                    joinDateFrom,
                    joinDateTo,
                    unpagedRequest
            );

            headers.set(
                    "X-Total-Count",
                    String.valueOf(allResults.getTotalElements())
            );

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(allResults.getContent());
        }

        EmployeePageResponse response = new EmployeePageResponse(
                result.getContent(),
                new PaginationResponse(
                        result.getNumber() + 1,
                        result.getSize(),
                        result.getTotalElements(),
                        result.getTotalPages()
                )
        );

        return ResponseEntity.ok()
                .headers(headers)
                .body(response);
    }

    // GET /employees/stats
    @GetMapping("/employees/stats")
    @PreAuthorize("hasRole('EMPLOYEE_ADMIN')")
    public EmployeeSummary statistics() {
        return service.summary();
    }

    // GET /employees/export
    @GetMapping("/employees/export")
    public List<EmployeeResponse> export(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) EmployeeStatus status,

            @RequestParam(required = false) BigDecimal salaryMin,
            @RequestParam(required = false) BigDecimal salaryMax,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate joinDateFrom,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate joinDateTo,

            @RequestParam(name = "_sort", required = false)
            String sortFields,

            @RequestParam(name = "_order", required = false)
            String sortOrders
    ) {
        Sort sort = buildSort(sortFields, sortOrders);
        Pageable pageable = Pageable.unpaged(sort);

        return service.search(
                q,
                department,
                location,
                status,
                salaryMin,
                salaryMax,
                joinDateFrom,
                joinDateTo,
                pageable
        ).getContent();
    }

    // GET /employees/{id}
    @GetMapping("/employees/{id}")
    public EmployeeResponse get(@PathVariable long id) {
        return service.get(id);
    }

    // POST /employees
    @PostMapping("/employees")
    @PreAuthorize("hasRole('EMPLOYEE_ADMIN')")
    public ResponseEntity<EmployeeResponse> create(
            @Valid @RequestBody EmployeeRequest request
    ) {
        EmployeeResponse result = service.create(request);

        return ResponseEntity
                .created(URI.create("/employees/" + result.id()))
                .body(result);
    }

    // PUT /employees/{id}
    @PutMapping("/employees/{id}")
    @PreAuthorize("hasRole('EMPLOYEE_ADMIN')")
    public EmployeeResponse update(
            @PathVariable long id,
            @Valid @RequestBody EmployeeRequest request
    ) {
        return service.update(id, request);
    }

    // DELETE /employees/{id}
    @DeleteMapping("/employees/{id}")
    @PreAuthorize("hasRole('EMPLOYEE_ADMIN')")
    public ResponseEntity<MessageResponse> delete(@PathVariable long id) {
        service.delete(id);

        return ResponseEntity.ok(
                new MessageResponse("Employee deleted successfully")
        );
    }

    /*
     * DELETE /employees
     * Body: {"ids": [1, 2, 3]}
     */
    @DeleteMapping("/employees")
    @PreAuthorize("hasRole('EMPLOYEE_ADMIN')")
    public ResponseEntity<MessageResponse> bulkDelete(
            @RequestBody BulkDeleteRequest request
    ) {
        if (request.ids() == null) {
            return ResponseEntity.badRequest().body(
                    new MessageResponse(
                            "Invalid request. Expected { ids: [...] }"
                    )
            );
        }

        int deletedCount = service.deleteAllByIds(request.ids());

        return ResponseEntity.ok(
                new MessageResponse(
                        deletedCount + " employee(s) deleted successfully"
                )
        );
    }

    // GET /departments
    @GetMapping("/departments")
    public List<String> departments() {
        return service.departments();
    }

    // GET /locations
    @GetMapping("/locations")
    public List<String> locations() {
        return service.locations();
    }

    // GET /designations
    @GetMapping("/designations")
    public List<String> designations() {
        return service.designations();
    }

    private Sort buildSort(String sortFields, String sortOrders) {
        if (sortFields == null || sortFields.isBlank()) {
            return Sort.unsorted();
        }

        String[] fields = sortFields.split(",");
        String[] orders = sortOrders == null
                ? new String[0]
                : sortOrders.split(",");

        List<Sort.Order> sortOrderList = new ArrayList<>();

        for (int i = 0; i < fields.length; i++) {
            String field = fields[i].trim();

            if (field.isBlank()) {
                continue;
            }

            String direction = i < orders.length
                    ? orders[i].trim()
                    : "asc";

            Sort.Direction sortDirection =
                    "desc".equalsIgnoreCase(direction)
                            ? Sort.Direction.DESC
                            : Sort.Direction.ASC;

            sortOrderList.add(
                    new Sort.Order(sortDirection, field)
            );
        }

        return sortOrderList.isEmpty()
                ? Sort.unsorted()
                : Sort.by(sortOrderList);
    }

    public record EmployeePageResponse(
            List<EmployeeResponse> data,
            PaginationResponse pagination
    ) {
    }

    public record PaginationResponse(
            int currentPage,
            int pageSize,
            long totalItems,
            int totalPages
    ) {
    }

    public record BulkDeleteRequest(List<Long> ids) {
    }

    public record MessageResponse(String message) {
    }
}