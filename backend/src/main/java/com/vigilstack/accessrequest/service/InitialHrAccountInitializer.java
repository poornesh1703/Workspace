
package com.vigilstack.accessrequest.service;

import com.vigilstack.accessrequest.model.UserAccount;
import com.vigilstack.accessrequest.model.UserRole;
import com.vigilstack.accessrequest.repo.UserAccountRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class InitialHrAccountInitializer implements CommandLineRunner {

    private final UserAccountRepository users;
    private final JdbcTemplate jdbcTemplate;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Value("${INITIAL_HR_FULL_NAME:}")
    private String fullName;

    @Value("${INITIAL_HR_EMAIL:}")
    private String email;

    @Value("${INITIAL_HR_MOBILE:}")
    private String mobileNumber;

    @Value("${INITIAL_HR_PASSWORD:}")
    private String password;

    public InitialHrAccountInitializer(
            UserAccountRepository users,
            JdbcTemplate jdbcTemplate) {
        this.users = users;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {

        // Convert the old H2 enum column to VARCHAR.
        // Existing employee and manager records are preserved.
        jdbcTemplate.execute(
            "ALTER TABLE users ALTER COLUMN role SET DATA TYPE VARCHAR(20)"
        );

        if (isBlank(fullName) && isBlank(email)
                && isBlank(mobileNumber) && isBlank(password)) {
            System.out.println("Initial HR setup is not configured.");
            return;
        }

        if (isBlank(fullName) || isBlank(email)
                || isBlank(mobileNumber) || isBlank(password)) {
            throw new IllegalStateException(
                "All INITIAL_HR environment variables must be configured."
            );
        }

        String normalizedEmail = email.trim().toLowerCase();

        var existing = users.findByEmailIgnoreCase(normalizedEmail);

        if (existing.isPresent()) {
            UserAccount account = existing.get();

            System.out.println("HR identity check:");
            System.out.println("Name matches: "
                + account.getFullName().equalsIgnoreCase(fullName.trim()));
            System.out.println("Stored mobile: "
                + maskMobile(account.getMobileNumber()));
            System.out.println("Configured mobile: "
                + maskMobile(mobileNumber));

            if (account.getRole() != UserRole.HR
                    && (!account.getFullName().equalsIgnoreCase(fullName.trim())
                    || !normalizeMobile(account.getMobileNumber())
                        .equals(normalizeMobile(mobileNumber)))) {
                throw new IllegalStateException(
                    "Existing account details do not match the configured HR identity."
                );
            }

            if (account.getRole() != UserRole.HR) {
                if (users.existsByRole(UserRole.HR)) {
                    throw new IllegalStateException(
                        "Another HR account already exists."
                    );
                }

                account.promoteToHr(encoder.encode(password));
                users.save(account);

                System.out.println(
                    "Existing account successfully promoted to HR."
                );
            } else {
                account.updateHrCredentials(
                    fullName.trim(),
                    mobileNumber.trim(),
                    encoder.encode(password)
                );
                users.save(account);
                System.out.println("Initial HR account already exists.");
            }

            return;
        }

        if (users.existsByRole(UserRole.HR)) {
            throw new IllegalStateException(
                "Another HR account already exists."
            );
        }

        UserAccount hr = new UserAccount(
            normalizedEmail,
            fullName.trim(),
            mobileNumber.trim(),
            encoder.encode(password),
            UserRole.HR
        );

        users.save(hr);

        System.out.println("Initial HR account created successfully.");
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String maskMobile(String value) {
        if (value == null || value.isBlank()) {
            return "[empty]";
        }

        String digits = value.replaceAll("\\D", "");

        String lastTwo = digits.length() >= 2
            ? digits.substring(digits.length() - 2)
            : digits;

        return "******" + lastTwo
            + " (digits: " + digits.length() + ")";
    }

    private String normalizeMobile(String value) {
        String digits = value.replaceAll("\\D", "");

        if (digits.length() == 12 && digits.startsWith("91")) {
            return digits.substring(2);
        }

        return digits;
    }
}
