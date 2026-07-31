package com.company.employees.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "employees", indexes = {
    @Index(name = "idx_employee_department", columnList = "department"),
    @Index(name = "idx_employee_location", columnList = "location"),
    @Index(name = "idx_employee_status", columnList = "status"),
    @Index(name = "idx_employee_manager", columnList = "manager_id")
})
@EntityListeners(AuditingEntityListener.class)
public class Employee {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Version private long version;
    @Column(name="first_name", nullable=false, length=80) private String firstName;
    @Column(name="last_name", nullable=false, length=80) private String lastName;
    @Column(nullable=false, unique=true, length=254) private String email;
    @Column(length=40) private String phone;
    @Column(nullable=false, length=100) private String department;
    @Column(nullable=false, length=120) private String designation;
    @Column(nullable=false, precision=15, scale=2) private BigDecimal salary;
    @Column(name="join_date", nullable=false) private LocalDate joinDate;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=20) private EmployeeStatus status;
    @Column(nullable=false, length=100) private String location;
    @Column(name="manager_id") private Long managerId;
    @Column(length=500) private String avatar;
    @CreatedDate @Column(name="created_at", nullable=false, updatable=false) private Instant createdAt;
    @LastModifiedDate @Column(name="updated_at", nullable=false) private Instant updatedAt;

    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public long getVersion(){return version;} public void setVersion(long version){this.version=version;}
    public String getFirstName(){return firstName;} public void setFirstName(String v){firstName=v;}
    public String getLastName(){return lastName;} public void setLastName(String v){lastName=v;}
    public String getEmail(){return email;} public void setEmail(String v){email=v;}
    public String getPhone(){return phone;} public void setPhone(String v){phone=v;}
    public String getDepartment(){return department;} public void setDepartment(String v){department=v;}
    public String getDesignation(){return designation;} public void setDesignation(String v){designation=v;}
    public BigDecimal getSalary(){return salary;} public void setSalary(BigDecimal v){salary=v;}
    public LocalDate getJoinDate(){return joinDate;} public void setJoinDate(LocalDate v){joinDate=v;}
    public EmployeeStatus getStatus(){return status;} public void setStatus(EmployeeStatus v){status=v;}
    public String getLocation(){return location;} public void setLocation(String v){location=v;}
    public Long getManagerId(){return managerId;} public void setManagerId(Long v){managerId=v;}
    public String getAvatar(){return avatar;} public void setAvatar(String v){avatar=v;}
    public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
