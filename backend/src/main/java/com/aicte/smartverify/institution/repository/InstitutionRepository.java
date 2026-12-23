package com.aicte.smartverify.institution.repository;

import com.aicte.smartverify.institution.entity.Institution;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InstitutionRepository extends JpaRepository<Institution, Long> {

    Optional<Institution> findByAicteCode(String aicteCode);

    boolean existsByAicteCode(String aicteCode);
}
