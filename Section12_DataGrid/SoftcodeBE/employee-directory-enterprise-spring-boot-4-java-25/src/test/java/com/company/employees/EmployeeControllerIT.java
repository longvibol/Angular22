package com.company.employees;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.company.employees.domain.Employee;
import com.company.employees.domain.EmployeeStatus;
import com.company.employees.repository.EmployeeRepository;

@SpringBootTest
@AutoConfigureMockMvc
class EmployeeControllerIT {

    @Autowired
    MockMvc mvc;

    @Autowired
    EmployeeRepository repository;

    @BeforeEach
    void setup() {
        repository.deleteAll();

        var employee = new Employee();
        employee.setFirstName("Ada");
        employee.setLastName("Lovelace");
        employee.setEmail("ada@company.com");
        employee.setDepartment("Engineering");
        employee.setDesignation("Engineer");
        employee.setSalary(new BigDecimal("100000"));
        employee.setJoinDate(LocalDate.of(2020, 1, 1));
        employee.setStatus(EmployeeStatus.ACTIVE);
        employee.setLocation("London");

        repository.save(employee);
    }

    @Test
    @WithMockUser(roles = "VIEWER")
    void searchesEmployees() throws Exception {
        mvc.perform(get("/api/v1/employees")
                .param("q", "Ada"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].email")
                .value("ada@company.com"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createsEmployee() throws Exception {
        mvc.perform(post("/api/v1/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "firstName": "Grace",
                      "lastName": "Hopper",
                      "email": "grace@company.com",
                      "department": "Engineering",
                      "designation": "Admiral",
                      "salary": 120000,
                      "joinDate": "2020-01-01",
                      "status": "active",
                      "location": "New York"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.fullName")
                .value("Grace Hopper"));
    }

    @Test
    @WithMockUser(roles = "VIEWER")
    void viewerCannotDelete() throws Exception {
        var id = repository.findAll().getFirst().getId();

        mvc.perform(delete("/api/v1/employees/{id}", id))
            .andExpect(status().isForbidden());
    }
}