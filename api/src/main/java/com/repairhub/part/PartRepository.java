package com.repairhub.part;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PartRepository extends JpaRepository<Part, Long> {

    List<Part> findAllByOrderByCategoryAscNameAsc();

    @Query("select p from Part p where p.stockQuantity < p.minimumQuantity order by p.name")
    List<Part> findLowStock();

    /** Locks the row so two technicians cannot take the last piece at the same time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Part p where p.id = :id")
    Optional<Part> findForUpdate(@Param("id") Long id);

    Optional<Part> findBySku(String sku);
}
