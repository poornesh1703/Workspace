
package com.vigilstack.accessrequest.web;

import com.vigilstack.accessrequest.model.EmployeeRecord;
import com.vigilstack.accessrequest.model.UserRole;
import com.vigilstack.accessrequest.service.HrEmployeeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/hr/employees")
public class HrEmployeeController {

    private final HrEmployeeService employeeService;

    public HrEmployeeController(HrEmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    // HR creates a new employee or manager
    @PostMapping
    public EmployeeRecord createEmployee(
            @Valid @RequestBody CreateEmployeeBody body) {

        return employeeService.createEmployee(
                body.fullName(),
                body.email(),
                body.mobileNumber(),
                body.role()
        );
    }

    // HR views all employee records
    @GetMapping
    public List<EmployeeRecord> getEmployees() {
        return employeeService.listEmployees();
    }

    public record CreateEmployeeBody(
            @NotBlank String fullName,
            @NotBlank @Email String email,
            @NotBlank String mobileNumber,
            @NotNull UserRole role
    ) {
    }
}
