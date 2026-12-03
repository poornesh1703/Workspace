
package com.vigilstack.accessrequest.service;

import com.vigilstack.accessrequest.model.EmployeeRecord;
import com.vigilstack.accessrequest.model.UserRole;
import com.vigilstack.accessrequest.repo.EmployeeRecordRepository;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HrEmployeeService {

    private final EmployeeRecordRepository repository;

    public HrEmployeeService(EmployeeRecordRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public EmployeeRecord createEmployee(
            String fullName,
            String email,
            String mobileNumber,
            UserRole role) {

        if (role != UserRole.EMPLOYEE && role != UserRole.MANAGER) {
            throw new IllegalArgumentException(
                    "Only Employee or Manager roles can be created.");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        if (repository.findByEmailIgnoreCase(normalizedEmail).isPresent()) {
            throw new IllegalArgumentException(
                    "An employee record with this email already exists.");
        }

        String employeeId;

        do {
            employeeId = "VS-" +
                    UUID.randomUUID().toString()
                            .substring(0, 8)
                            .toUpperCase(Locale.ROOT);
        } while (repository.existsByEmployeeId(employeeId));

        EmployeeRecord employee = new EmployeeRecord(
                employeeId,
                fullName.trim(),
                normalizedEmail,
                mobileNumber.trim(),
                role
        );

        return repository.save(employee);
    }

    public List<EmployeeRecord> listEmployees() {
        return repository.findAll();
    }
}
