
package com.sim.portal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
public class SecurityConfig {

    @Value("${ADMIN_USERNAME}")
    private String adminUsername;

    @Value("${ADMIN_PASSWORD}")
    private String adminPassword;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(
            PasswordEncoder passwordEncoder) {

        UserDetails admin = User.withUsername(adminUsername)
                .password(passwordEncoder.encode(adminPassword))
                .roles("ADMIN")
                .build();

        return new InMemoryUserDetailsManager(admin);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http.csrf(csrf -> csrf
                .csrfTokenRepository(
                        CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(
                        new CsrfTokenRequestAttributeHandler()));

        http.authorizeHttpRequests(auth -> auth

                // Public pages and activation APIs
                .requestMatchers(
                        "/", "/index.html",
                        "/css/**", "/js/**", "/images/**",
                        "/admin/login.html",
                        "/api/sims/validate",
                        "/api/customers/basic-validation",
                        "/api/customers/personal-validation",
                        "/api/customers/address",
                        "/api/customers/id-validation")
                .permitAll()

                // Admin-only APIs
                .requestMatchers(
                        "/api/sims",
                        "/api/customers",
                        "/api/customers/admin",
                        "/api/customers/*")
                .hasRole("ADMIN")

                // Admin pages
                .requestMatchers("/admin/**")
                .hasRole("ADMIN")

                .anyRequest()
                .permitAll());

        http.formLogin(form -> form
                .loginPage("/admin/login.html")
                .loginProcessingUrl("/admin/login")
                .defaultSuccessUrl("/admin/dashboard.html", true)
                .permitAll());

        http.logout(logout -> logout
                .logoutUrl("/admin/logout")
                .logoutSuccessUrl("/admin/login.html?logout"));

        return http.build();
    }
}
