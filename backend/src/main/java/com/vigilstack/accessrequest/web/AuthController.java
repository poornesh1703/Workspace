
package com.vigilstack.accessrequest.web;

import com.vigilstack.accessrequest.model.EmployeeRecord;
import com.vigilstack.accessrequest.model.UserAccount;
import com.vigilstack.accessrequest.model.UserRole;
import com.vigilstack.accessrequest.repo.EmployeeRecordRepository;
import com.vigilstack.accessrequest.repo.UserAccountRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record LoginCredentials(
            @Size(max = 100, message = "Name must be 100 characters or fewer.")
            String fullName,

            @NotBlank(message = "Email is required.")
            @Email(message = "Enter a valid email address.")
            String email,

            @NotBlank(message = "Password is required.")
            String password,

            UserRole role) {
    }

    public record Registration(
            @NotBlank(message = "Name is required.")
            @Size(max = 100, message = "Name must be 100 characters or fewer.")
            String fullName,

            @NotBlank(message = "Email is required.")
            @Email(message = "Enter a valid email address.")
            @Size(max = 254, message = "Email must be 254 characters or fewer.")
            String email,

            @NotBlank(message = "Mobile number is required.")
            @Size(max = 24, message = "Enter a valid mobile number.")
            String mobileNumber,

            @NotBlank(message = "Password is required.")
            @Size(min = 8, max = 72,
                    message = "Password must be between 8 and 72 characters.")
            String password,

            @NotNull(message = "Choose an account type.")
            UserRole role,

            @NotBlank(message = "HR Employee ID is required.")
            @Size(max = 30, message = "Invalid HR Employee ID.")
            String employeeId) {
    }

    public record ProfileUpdate(
            @NotBlank(message = "Name is required.")
            @Size(max = 100, message = "Name must be 100 characters or fewer.")
            String fullName,

            @NotBlank(message = "Email is required.")
            @Email(message = "Enter a valid email address.")
            @Size(max = 254, message = "Email must be 254 characters or fewer.")
            String email,

            @NotBlank(message = "Mobile number is required.")
            @Size(max = 24, message = "Enter a valid mobile number.")
            String mobileNumber,

            @NotBlank(message = "Current password is required.")
            String currentPassword,

            @Size(max = 350000,
                    message = "Profile photo must be 256 KB or smaller.")
            @Pattern(
                    regexp = "^data:image/(png|jpeg|webp);base64,[A-Za-z0-9+/]+={0,2}$",
                    message = "Profile photo must be a PNG, JPEG or WebP image."
            )
            String profilePhoto) {
    }

    private final UserAccountRepository users;
    private final EmployeeRecordRepository employees;
    private final SecurityContextRepository securityContextRepository;

    private final BCryptPasswordEncoder encoder =
            new BCryptPasswordEncoder();

    public AuthController(
            UserAccountRepository users,
            EmployeeRecordRepository employees,
            SecurityContextRepository securityContextRepository) {

        this.users = users;
        this.employees = employees;
        this.securityContextRepository = securityContextRepository;
    }

    // EMPLOYEE AND MANAGER REGISTRATION USING HR EMPLOYEE ID

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String, String> register(
            @Valid @RequestBody Registration body) {

        String fullName = body.fullName().trim();
        String email = body.email().trim().toLowerCase(Locale.ROOT);
        String mobileNumber = normalizeMobileNumber(body.mobileNumber());
        String employeeId = body.employeeId()
                .trim()
                .toUpperCase(Locale.ROOT);

        UserRole role = body.role();

        if (role != UserRole.EMPLOYEE && role != UserRole.MANAGER) {
            throw new IllegalArgumentException(
                    "Only Employee and Manager accounts can register.");
        }

        // Lock the HR record while checking and registering it.
        EmployeeRecord employee = employees
                .findByEmployeeIdForRegistration(employeeId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid HR Employee ID. Contact HR."));

        // Check whether HR has deactivated or terminated this employee.
        if (!"ACTIVE".equalsIgnoreCase(employee.getStatus())) {
            throw new IllegalArgumentException(
                    "This employee record is inactive or terminated.");
        }

        // Prevent the same HR Employee ID from being used twice.
        if (employee.isRegistered()) {
            throw new IllegalArgumentException(
                    "This HR Employee ID has already been used.");
        }

        // Check the role created by HR.
        if (employee.getRole() != role) {
            throw new IllegalArgumentException(
                    "Selected account type does not match the HR record.");
        }

        // Check the employee's name.
        if (!employee.getFullName().trim().equalsIgnoreCase(fullName)) {
            throw new IllegalArgumentException(
                    "Name does not match the HR employee record.");
        }

        // Check the employee's email.
        if (!employee.getEmail().trim().equalsIgnoreCase(email)) {
            throw new IllegalArgumentException(
                    "Email does not match the HR employee record.");
        }

        // Check the employee's mobile number.
        String hrMobile = normalizeMobileNumber(
                employee.getMobileNumber());

        if (!hrMobile.equals(mobileNumber)) {
            throw new IllegalArgumentException(
                    "Mobile number does not match the HR employee record.");
        }

        // Prevent duplicate user accounts.
        if (users.findByEmailIgnoreCase(email).isPresent()) {
            throw new IllegalArgumentException(
                    "That email address is already registered.");
        }

        if (users.findByMobileNumber(mobileNumber).isPresent()) {
            throw new IllegalArgumentException(
                    "That mobile number is already registered.");
        }

        // Create the account with a BCrypt password hash.
        UserAccount user = users.save(
                new UserAccount(
                        email,
                        fullName,
                        mobileNumber,
                        encoder.encode(body.password()),
                        role
                )
        );

        // Mark the HR Employee ID as used.
        employee.markRegistered();
        employees.save(employee);

        return profileResponse(user);
    }

    // LOGIN

    @PostMapping("/login")
    public Map<String, String> login(
            @Valid @RequestBody LoginCredentials body,
            HttpServletRequest request,
            HttpServletResponse response) {

        UserRole role = body.role() == null
                ? UserRole.EMPLOYEE
                : body.role();

        UserAccount user = users
                .findByEmailIgnoreCase(body.email().trim())
                .filter(account -> account.getRole() == role)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Account not found. Register first."));

        if (body.fullName() != null
                && !body.fullName().isBlank()
                && !user.getFullName().equalsIgnoreCase(body.fullName().trim())) {
            throw new IllegalArgumentException(
                    "Account details do not match.");
        }

        if (!encoder.matches(body.password(), user.getPasswordHash())) {
            throw new IllegalArgumentException(
                    "Incorrect password.");
        }

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        user.getId().toString(),
                        null,
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_" + user.getRole().name()
                                )
                        )
                );

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        request.getSession(true);

        securityContextRepository.saveContext(
                context,
                request,
                response
        );

        return profileResponse(user);
    }

    // PROFILE UPDATE

    @PutMapping("/profile/{id}")
    public Map<String, String> updateProfile(
            @PathVariable Long id,
            @RequestParam UserRole role,
            @Valid @RequestBody ProfileUpdate body) {

        UserAccount user = users.findByIdAndRole(id, role)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Account not found."));

        if (!encoder.matches(
                body.currentPassword(),
                user.getPasswordHash())) {

            throw new IllegalArgumentException(
                    "Current password is incorrect.");
        }

        String fullName = body.fullName().trim();
        String email = body.email().trim().toLowerCase(Locale.ROOT);
        String mobileNumber = normalizeMobileNumber(
                body.mobileNumber());

        users.findByEmailIgnoreCase(email)
                .filter(account -> !account.getId().equals(id))
                .ifPresent(account -> {
                    throw new IllegalArgumentException(
                            "That email address is already registered.");
                });

        users.findByMobileNumber(mobileNumber)
                .filter(account -> !account.getId().equals(id))
                .ifPresent(account -> {
                    throw new IllegalArgumentException(
                            "That mobile number is already registered.");
                });

        user.updateProfile(
                fullName,
                email,
                mobileNumber,
                body.profilePhoto()
        );

        users.save(user);

        return profileResponse(user);
    }

    // PROFILE RESPONSE

    private Map<String, String> profileResponse(UserAccount user) {

        Map<String, String> response = new HashMap<>();

        response.put("id", user.getId().toString());
        response.put("fullName", user.getFullName());
        response.put("email", user.getEmail());
        response.put("mobileNumber", user.getMobileNumber());
        response.put("role", user.getRole().name());

        if (user.getProfilePhoto() != null) {
            response.put("profilePhoto", user.getProfilePhoto());
        }

        return response;
    }

    // MOBILE NUMBER VALIDATION

    private String normalizeMobileNumber(String value) {

        String mobileNumber = value.trim()
                .replaceAll("[\\s().-]", "");

        if (!mobileNumber.matches("\\+?[1-9][0-9]{6,14}")) {
            throw new IllegalArgumentException(
                    "Enter a valid mobile number with 7 to 15 digits.");
        }

        return mobileNumber;
    }

    // LOGOUT

    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletRequest request) {

        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        SecurityContextHolder.clearContext();

        Map<String, String> response = new HashMap<>();

        response.put("message", "Logged out successfully.");

        return response;
    }

    // CURRENT LOGGED-IN USER

    @GetMapping("/me")
    public Map<String, String> currentUser() {

        var authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getPrincipal().equals("anonymousUser")) {

            throw new IllegalArgumentException("Not logged in.");
        }

        Long userId = Long.valueOf(authentication.getName());

        UserAccount user = users.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Account not found."));

        return profileResponse(user);
    }

    // CSRF TOKEN

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken csrfToken) {

        Map<String, String> response = new HashMap<>();

        response.put("token", csrfToken.getToken());

        return response;
    }
}
