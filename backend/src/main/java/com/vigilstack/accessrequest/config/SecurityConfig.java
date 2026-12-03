
package com.vigilstack.accessrequest.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository)
            throws Exception {

        CookieCsrfTokenRepository csrfRepository =
                CookieCsrfTokenRepository.withHttpOnlyFalse();

        http
            .securityContext(context -> context
                .securityContextRepository(securityContextRepository)
            )
            .csrf(csrf -> csrf
                .csrfTokenRepository(csrfRepository)
                .csrfTokenRequestHandler(
                    new CsrfTokenRequestAttributeHandler()
                )
            )
            .authorizeHttpRequests(auth -> auth

                .requestMatchers(
                    "/api/auth/login",
                    "/api/auth/register",
                    "/api/auth/me",
                    "/api/auth/csrf"
                ).permitAll()

                // Only managers can approve or reject.
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/requests/*/approve",
                    "/api/requests/*/reject"
                ).hasRole("MANAGER")

                // HR can view the request queue but cannot create or decide requests.
                .requestMatchers(HttpMethod.GET, "/api/requests/**")
                .hasAnyRole("EMPLOYEE", "MANAGER", "HR")

                // Only employees and managers can create or decide requests.
                .requestMatchers("/api/requests/**")
                .hasAnyRole("EMPLOYEE", "MANAGER")

                // HR-only endpoints.
                .requestMatchers("/api/hr/**")
                .hasRole("HR")

                // All remaining endpoints require login.
                .anyRequest().authenticated()
            )
            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable());

        return http.build();
    }
}
