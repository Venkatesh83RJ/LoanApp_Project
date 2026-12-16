package com.acme.loanplatform.config;

import com.acme.loanplatform.user.AppUser;
import com.acme.loanplatform.user.AppUserRepository;
import com.acme.loanplatform.user.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Locale;

@Configuration
public class AdminBootstrap {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    @Bean
    ApplicationRunner createBootstrapAdmin(
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap.admin-email:}") String adminEmail,
            @Value("${app.bootstrap.admin-password:}") String adminPassword
    ) {
        return args -> {
            if (adminEmail == null || adminEmail.isBlank()
                    || adminPassword == null || adminPassword.isBlank()) {
                log.info("Bootstrap administrator not configured; skipping admin creation.");
                return;
            }

            String normalizedEmail = adminEmail.trim().toLowerCase(Locale.ROOT);
            if (!userRepository.existsByEmail(normalizedEmail)) {
                AppUser admin = new AppUser(
                        "System Administrator",
                        normalizedEmail,
                        passwordEncoder.encode(adminPassword),
                        Role.ADMIN
                );
                userRepository.save(admin);
                log.info("Bootstrap administrator created for configured email.");
            }
        };
    }
}
