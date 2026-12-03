package com.repairhub.worklog;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkLogRepository extends JpaRepository<WorkLogEntry, Long> {

    @Query("select w from WorkLogEntry w join fetch w.technician where w.order.id = :orderId order by w.createdAt, w.id")
    List<WorkLogEntry> findByOrderId(@Param("orderId") Long orderId);

    boolean existsByOrderId(Long orderId);

    @Query("select coalesce(sum(w.minutesSpent), 0) from WorkLogEntry w where w.order.id = :orderId")
    long totalMinutes(@Param("orderId") Long orderId);
}
