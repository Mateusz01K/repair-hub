package com.repairhub.issue;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IssueRepository extends JpaRepository<Issue, Long> {

    @Query("select i from Issue i join fetch i.reportedBy where i.order.id = :orderId order by i.createdAt, i.id")
    List<Issue> findByOrderId(@Param("orderId") Long orderId);

    @Query("select i from Issue i join fetch i.reportedBy where i.id = :id and i.order.id = :orderId")
    Optional<Issue> findInOrder(@Param("orderId") Long orderId, @Param("id") Long id);

    long countByOrderIdAndStatus(Long orderId, IssueStatus status);
}
