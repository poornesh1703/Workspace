
package com.vigilstack.accessrequest.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
public class AccessRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String employeeName;

    // Account ID of the employee who created this request.
    // Nullable so existing requests remain in the database.
    private Long employeeAccountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_system")
    private SystemName system;

    @Column(length = 1000)
    private String reason;

    @Enumerated(EnumType.STRING)
    private RequestStatus status;

    private Instant createdAt;

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "request_id")
    @OrderBy("timestamp ASC, id ASC")
    private List<HistoryEntry> history = new ArrayList<>();

    protected AccessRequest() {
    }

    public AccessRequest(
            String employeeName,
            Long employeeAccountId,
            SystemName system,
            String reason) {

        this.employeeName = employeeName;
        this.employeeAccountId = employeeAccountId;
        this.system = system;
        this.reason = reason;
        this.status = RequestStatus.PENDING;
        this.createdAt = Instant.now();

        this.history.add(
                new HistoryEntry(
                        HistoryAction.CREATED,
                        employeeName,
                        reason
                )
        );
    }

    public void approve(String manager) {
        requirePending();

        this.status = RequestStatus.APPROVED;

        this.history.add(
                new HistoryEntry(
                        HistoryAction.APPROVED,
                        manager,
                        null
                )
        );
    }

    public void reject(String manager, String reason) {
        requirePending();

        this.status = RequestStatus.REJECTED;

        this.history.add(
                new HistoryEntry(
                        HistoryAction.REJECTED,
                        manager,
                        reason
                )
        );
    }

    private void requirePending() {
        if (status != RequestStatus.PENDING) {
            throw new IllegalStateException(
                    "Request is already " + status
                            + " and cannot be changed."
            );
        }
    }

    public Long getId() {
        return id;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public Long getEmployeeAccountId() {
        return employeeAccountId;
    }

    public SystemName getSystem() {
        return system;
    }

    public String getReason() {
        return reason;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<HistoryEntry> getHistory() {
        return history;
    }
}
