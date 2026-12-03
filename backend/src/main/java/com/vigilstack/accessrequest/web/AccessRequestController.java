
package com.vigilstack.accessrequest.web;

import com.vigilstack.accessrequest.model.AccessRequest;
import com.vigilstack.accessrequest.model.SystemName;
import com.vigilstack.accessrequest.model.UserAccount;
import com.vigilstack.accessrequest.model.UserRole;
import com.vigilstack.accessrequest.repo.UserAccountRepository;
import com.vigilstack.accessrequest.service.AccessRequestService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/requests")
public class AccessRequestController {

    public record CreateBody(
            @NotNull(message = "System is required.")
            SystemName system,

            @NotBlank(message = "Reason is required.")
            String reason
    ) {}

    public record ApproveBody(
            @NotBlank(message = "Manager name is required.")
            String managerName
    ) {}

    public record RejectBody(
            @NotBlank(message = "Manager name is required.")
            String managerName,

            @NotBlank(message = "A reason is required when rejecting.")
            String reason
    ) {}

    private final AccessRequestService service;
    private final UserAccountRepository userRepository;

    public AccessRequestController(
            AccessRequestService service,
            UserAccountRepository userRepository) {

        this.service = service;
        this.userRepository = userRepository;
    }

    private UserAccount getLoggedInUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please log in."
            );
        }

        try {
            Long userId = Long.parseLong(authentication.getName());

            return userRepository.findById(userId)
                    .orElseThrow(() ->
                            new ResponseStatusException(
                                    HttpStatus.UNAUTHORIZED,
                                    "User account not found."
                            )
                    );

        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid user session."
            );
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccessRequest create(
            @Valid @RequestBody CreateBody body) {

        UserAccount user = getLoggedInUser();

        if (user.getRole() != UserRole.EMPLOYEE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only employees can create access requests."
            );
        }

        return service.create(
                user.getFullName(),
                user.getId(),
                body.system(),
                body.reason()
        );
    }

    @GetMapping
    public List<AccessRequest> list() {

        UserAccount user = getLoggedInUser();

        if (user.getRole() == UserRole.MANAGER) {
            return service.listAll();
        }

        if (user.getRole() == UserRole.HR) {
            return service.listAll();
        }

        if (user.getRole() == UserRole.EMPLOYEE) {
            return service.listByEmployee(user.getId());
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You are not allowed to view access requests."
        );
    }

    @PostMapping("/{id}/approve")
    public AccessRequest approve(
            @PathVariable Long id,
            @Valid @RequestBody ApproveBody body) {

        UserAccount user = getLoggedInUser();

        if (user.getRole() != UserRole.MANAGER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only managers can approve requests."
            );
        }

        return service.approve(id, user.getFullName());
    }

    @PostMapping("/{id}/reject")
    public AccessRequest reject(
            @PathVariable Long id,
            @Valid @RequestBody RejectBody body) {

        UserAccount user = getLoggedInUser();

        if (user.getRole() != UserRole.MANAGER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only managers can reject requests."
            );
        }

        return service.reject(
                id,
                user.getFullName(),
                body.reason()
        );
    }
}
