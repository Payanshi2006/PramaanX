package com.aicte.smartverify.anomaly.repository;

import com.aicte.smartverify.anomaly.entity.Anomaly;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnomalyRepository extends JpaRepository<Anomaly, Long> {}
