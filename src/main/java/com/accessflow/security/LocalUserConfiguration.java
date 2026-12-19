package com.accessflow.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@Profile("local")
public class LocalUserConfiguration {

    @Bean
    UserDetailsService localUserDetailsService(
            PasswordEncoder passwordEncoder,
            @Value("${accessflow.local-users.requester-password}") String requesterPassword,
            @Value("${accessflow.local-users.requester2-password:${accessflow.local-users.requester-password}}") String requester2Password,
            @Value("${accessflow.local-users.approver-password}") String approverPassword,
            @Value("${accessflow.local-users.fulfiller-password}") String fulfillerPassword,
            @Value("${accessflow.local-users.admin-password}") String adminPassword) {

        UserDetails requester = user("requester", requesterPassword, "REQUESTER", passwordEncoder);
        UserDetails requester2 = user("requester2", requester2Password, "REQUESTER", passwordEncoder);
        UserDetails approver = user("approver", approverPassword, "APPROVER", passwordEncoder);
        UserDetails fulfiller = user("fulfiller", fulfillerPassword, "IT_FULFILLER", passwordEncoder);
        UserDetails admin = user("admin", adminPassword, "ADMIN", passwordEncoder);

        return new InMemoryUserDetailsManager(requester, requester2, approver, fulfiller, admin);
    }

    private UserDetails user(
            String username,
            String rawPassword,
            String role,
            PasswordEncoder passwordEncoder) {
        return User.withUsername(username)
                .password(passwordEncoder.encode(rawPassword))
                .roles(role)
                .build();
    }
}
