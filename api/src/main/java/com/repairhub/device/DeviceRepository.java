package com.repairhub.device;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DeviceRepository extends JpaRepository<Device, Long> {

    @EntityGraph(attributePaths = "customer")
    @Query("select d from Device d where :customerId is null or d.customer.id = :customerId")
    Page<Device> findByCustomer(@Param("customerId") Long customerId, Pageable pageable);
}
