package com.repairhub.part;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PartUsageRepository extends JpaRepository<PartUsage, Long> {

    @Query("select u from PartUsage u join fetch u.part where u.order.id = :orderId order by u.usedAt, u.id")
    List<PartUsage> findByOrderId(@Param("orderId") Long orderId);

    @Query("""
            select coalesce(sum(u.quantity * u.part.unitPrice), 0) from PartUsage u
            where u.order.id = :orderId
            """)
    BigDecimal partsCost(@Param("orderId") Long orderId);
}
