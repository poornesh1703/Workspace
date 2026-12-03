
package com.vigilstack.accessrequest.service;

import com.vigilstack.accessrequest.model.AccessRequest;
import com.vigilstack.accessrequest.model.SystemName;
import com.vigilstack.accessrequest.repo.AccessRequestRepository;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccessRequestService {

    private final AccessRequestRepository repository;

    public AccessRequestService(AccessRequestRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public AccessRequest create(
            String employeeName,
            Long employeeAccountId,
            SystemName system,
            String reason) {

        return repository.save(
                new AccessRequest(
                        employeeName.trim(),
                        employeeAccountId,
                        system,
                        reason.trim()
                )
        );
    }

    // Managers can see all requests.
    @Transactional(readOnly = true)
    public List<AccessRequest> listAll() {
        return repository.findAllByOrderByCreatedAtDesc();
    }

    // Employees can see only their own requests.
    @Transactional(readOnly = true)
    public List<AccessRequest> listByEmployee(Long employeeAccountId) {
        return repository.findByEmployeeAccountIdOrderByCreatedAtDesc(
                employeeAccountId
        );
    }

    @Transactional
    public AccessRequest approve(Long id, String managerName) {
        AccessRequest request = find(id);
        request.approve(managerName.trim());
        return request;
    }

    @Transactional
    public AccessRequest reject(
            Long id,
            String managerName,
            String reason) {

        AccessRequest request = find(id);
        request.reject(managerName.trim(), reason.trim());
        return request;
    }

    private AccessRequest find(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Request " + id + " not found."
                        )
                );
    }
}
