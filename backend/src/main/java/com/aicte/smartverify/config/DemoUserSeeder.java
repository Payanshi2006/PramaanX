package com.aicte.smartverify.config;

import com.aicte.smartverify.auth.entity.Role;
import com.aicte.smartverify.auth.entity.RoleName;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.auth.repository.RoleRepository;
import com.aicte.smartverify.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.seed.demo-users", havingValue = "true")
@RequiredArgsConstructor
public class DemoUserSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.demo-password:${DEMO_USER_PASSWORD:}}")
    private String demoPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (demoPassword == null || demoPassword.length() < 8) {
            log.warn("Skipping demo user seeding: set DEMO_USER_PASSWORD (min 8 characters) when app.seed.demo-users=true");
            return;
        }

        seedUser("Demo Admin", "admin@smartverify.local", RoleName.ADMIN);
        seedUser("Demo Officer", "officer@smartverify.local", RoleName.OFFICER);
        seedUser("Demo Institution", "institution@smartverify.local", RoleName.INSTITUTION);
    }

    private void seedUser(String fullName, String email, RoleName roleName) {
        if (userRepository.existsByEmail(email)) {
            return;
        }

        Role role = roleRepository.findByName(roleName)
                .orElseGet(() -> roleRepository.save(Role.builder()
                        .name(roleName)
                        .description("Default role: " + roleName)
                        .build()));

        User user = User.builder()
                .fullName(fullName)
                .email(email)
                .password(passwordEncoder.encode(demoPassword))
                .role(role)
                .active(true)
                .build();

        userRepository.save(user);
        log.info("Seeded demo user: {} ({})", email, roleName);
    }
}
