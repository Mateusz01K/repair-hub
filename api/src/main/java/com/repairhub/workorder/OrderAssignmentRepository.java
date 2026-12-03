package com.repairhub.workorder;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderAssignmentRepository extends JpaRepository<OrderAssignment, OrderAssignment.Key> {

    @Query("select a from OrderAssignment a join fetch a.technician where a.order.id = :orderId order by a.assignedAt")
    List<OrderAssignment> findByOrderId(@Param("orderId") Long orderId);
}
