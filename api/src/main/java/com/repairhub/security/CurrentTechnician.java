package com.repairhub.security;

import com.repairhub.common.NotFoundException;
import com.repairhub.technician.Technician;
import com.repairhub.technician.TechnicianRepository;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/** Resolves the technician behind the JWT of the current request. */
@Component
public class CurrentTechnician {

    private final TechnicianRepository technicians;

    public CurrentTechnician(TechnicianRepository technicians) {
        this.technicians = technicians;
    }

    public Optional<Long> id() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return Optional.of(Long.valueOf(jwt.getSubject()));
        }
        return Optional.empty();
    }

    public Technician require() {
        Long id = id().orElseThrow(() -> new IllegalStateException("No technician in the security context"));
        return technicians.findById(id).orElseThrow(() -> new NotFoundException("Technician", id));
    }

    public Optional<Technician> optional() {
        return id().flatMap(technicians::findById);
    }
}
