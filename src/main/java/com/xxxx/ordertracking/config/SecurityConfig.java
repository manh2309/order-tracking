package com.xxxx.ordertracking.config;

import com.xxxx.ordertracking.common.exception.ErrorCode;
import com.xxxx.ordertracking.entity.Account;
import com.xxxx.ordertracking.repository.AccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
            @Value("${app.security.session-login:false}") boolean sessionLogin) throws Exception {
        return http.sessionManagement(session -> session.sessionCreationPolicy(
                        sessionLogin ? SessionCreationPolicy.IF_REQUIRED : SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize ->
                        authorize.requestMatchers("/api/csrf").authenticated()
                                .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/v1/orders", "/api/v1/orders/*/cancel", "/api/v1/orders/*/confirm-receipt", "/api/v1/orders/*/return-requests").hasRole("CUSTOMER")
                                .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/v1/orders", "/api/v1/orders/*", "/api/v1/orders/*/tracking").hasRole("CUSTOMER")
                                .requestMatchers("/api/v1/cart-item/**", "/api/v1/checkout/**").hasRole("CUSTOMER")
                                .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/v1/orders/*/confirm", "/api/v1/orders/*/shipment", "/api/v1/return-requests/*/decision").hasRole("ADMIN")
                                .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/v1/shipments/*/events").hasRole("SHIPPER")
                                .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/v1/admin/statistics/orders/by-status").hasRole("ADMIN")
                                .anyRequest().denyAll())
                .httpBasic(basic -> {
                    if (sessionLogin) {
                        basic.securityContextRepository(new HttpSessionSecurityContextRepository());
                    }
                })
                .build();
    }

    @Bean
    BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(AccountRepository accounts) {
        return username -> {
            Account account = accounts.findByUsername(username)
                    .orElseThrow(() -> new UsernameNotFoundException(ErrorCode.ACCOUNT_NOT_FOUND.getMessage()));

            return new AccountPrincipal(
                    account.getId(),
                    account.getUsername(),
                    account.getPassword(),
                    account.getRole().getCode(),
                    account.getDeleted() == 0 && account.getStatus() == 1
            );
        };
    }
}
