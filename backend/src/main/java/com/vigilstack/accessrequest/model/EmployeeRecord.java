
package com.vigilstack.accessrequest.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "employee_records")
public class EmployeeRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false, unique = true)
    private String employeeId;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String email;

    @Column(name = "mobile_number", nullable = false)
    private String mobileNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role;

    @Column(nullable = false)
    private String status = "ACTIVE";

    @Column(nullable = false)
    private boolean registered = false;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected EmployeeRecord() {
    }

    public EmployeeRecord(
            String employeeId,
            String fullName,
            String email,
            String mobileNumber,
            UserRole role) {

        this.employeeId = employeeId;
        this.fullName = fullName;
        this.email = email;
        this.mobileNumber = mobileNumber;
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getMobileNumber() {
        return mobileNumber;
    }

    public UserRole getRole() {
        return role;
    }

    public String getStatus() {
        return status;
    }

    public boolean isRegistered() {
        return registered;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void markRegistered() {
        this.registered = true;
    }

    public void updateDetails(
            String fullName,
            String email,
            String mobileNumber) {

        this.fullName = fullName;
        this.email = email;
        this.mobileNumber = mobileNumber;
    }

    public void deactivate() {
        this.status = "INACTIVE";
    }

    public void terminate() {
        this.status = "TERMINATED";
    }
}
