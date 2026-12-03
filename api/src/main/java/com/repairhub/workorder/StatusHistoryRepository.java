package com.repairhub.workorder;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StatusHistoryRepository extends JpaRepository<StatusHistoryEntry, Long> {

    @Query("""
            select h from StatusHistoryEntry h left join fetch h.changedBy
            where h.order.id = :orderId order by h.changedAt, h.id
            """)
    List<StatusHistoryEntry> findByOrderId(@Param("orderId") Long orderId);
}
