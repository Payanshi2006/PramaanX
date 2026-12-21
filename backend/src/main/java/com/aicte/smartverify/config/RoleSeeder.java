package com.aicte.smartverify.config;

import com.aicte.smartverify.auth.entity.Role;
import com.aicte.smartverify.auth.entity.RoleName;
import com.aicte.smartverify.auth.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class RoleSeeder implements ApplicationRunner {

    private final RoleRepository roleRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedRole(RoleName.ADMIN, "System administrator with full access");
        seedRole(RoleName.OFFICER, "AICTE verification officer who reviews applications and compliance");
        seedRole(RoleName.INSTITUTION, "Institution user who submits applications and documents");
    }

    private void seedRole(RoleName roleName, String description) {
        if (!roleRepository.existsByName(roleName)) {
            Role role = Role.builder()
                    .name(roleName)
                    .description(description)
                    .build();
            roleRepository.save(role);
            log.info("Seeded default role: {}", roleName);
        }
    }
}
