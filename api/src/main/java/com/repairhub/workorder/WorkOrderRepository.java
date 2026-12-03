package com.repairhub.workorder;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long>, JpaSpecificationExecutor<WorkOrder> {

    @Override
    @EntityGraph(attributePaths = {"customer", "device"})
    Page<WorkOrder> findAll(Specification<WorkOrder> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"customer", "device"})
    Optional<WorkOrder> findWithDetailsById(Long id);

    Optional<WorkOrder> findByNumber(String number);

    @Query("select max(o.number) from WorkOrder o where o.number like concat(:prefix, '%')")
    Optional<String> findLastNumber(@Param("prefix") String prefix);
}
