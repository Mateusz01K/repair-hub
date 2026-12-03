package com.repairhub.technician;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TechnicianRepository extends JpaRepository<Technician, Long> {

    Optional<Technician> findByEmailIgnoreCase(String email);

    List<Technician> findAllByOrderByFullNameAsc();
}
