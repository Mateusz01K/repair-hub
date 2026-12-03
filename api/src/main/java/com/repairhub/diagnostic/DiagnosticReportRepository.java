package com.repairhub.diagnostic;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiagnosticReportRepository extends JpaRepository<DiagnosticReport, Long> {

    List<DiagnosticReport> findByOrderIdOrderByCreatedAtDescIdDesc(Long orderId);

    boolean existsByOrderIdAndOverallResult(Long orderId, DiagnosticResult result);
}
