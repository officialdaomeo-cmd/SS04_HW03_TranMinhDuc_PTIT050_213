package com.rikkeiacademy.logistics.repository;

import com.rikkeiacademy.logistics.entity.IncidentReport;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IncidentRepository extends JpaRepository<IncidentReport, Long> {
}
