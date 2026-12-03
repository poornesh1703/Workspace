
package com.vigilstack.accessrequest.repo;

import com.vigilstack.accessrequest.model.EmployeeRecord;

import jakarta.persistence.LockModeType;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeRecordRepository
        extends JpaRepository<EmployeeRecord, Long> {

    Optional<EmployeeRecord> findByEmployeeId(String employeeId);

    boolean existsByEmployeeId(String employeeId);

    Optional<EmployeeRecord> findByEmailIgnoreCase(String email);

    // Prevent two registration attempts from using the same ID simultaneously.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM EmployeeRecord e WHERE e.employeeId = :employeeId")
    Optional<EmployeeRecord> findByEmployeeIdForRegistration(
            @Param("employeeId") String employeeId
    );
}
