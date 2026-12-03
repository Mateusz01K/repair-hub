package com.repairhub.technician;

import com.repairhub.common.BusinessRuleException;
import com.repairhub.common.ConflictException;
import com.repairhub.common.NotFoundException;
import com.repairhub.technician.TechnicianDtos.TechnicianRequest;
import com.repairhub.technician.TechnicianDtos.TechnicianResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Technicians are never deleted (they own work log entries); deactivate them instead. */
@RestController
@RequestMapping("/api/technicians")
public class TechnicianController {

    private final TechnicianRepository technicians;
    private final PasswordEncoder passwordEncoder;

    public TechnicianController(TechnicianRepository technicians, PasswordEncoder passwordEncoder) {
        this.technicians = technicians;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public List<TechnicianResponse> list() {
        return technicians.findAllByOrderByFullNameAsc().stream().map(TechnicianResponse::from).toList();
    }

    @GetMapping("/{id}")
    public TechnicianResponse get(@PathVariable Long id) {
        return TechnicianResponse.from(find(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public TechnicianResponse create(@Valid @RequestBody TechnicianRequest request) {
        if (request.password() == null) {
            throw new BusinessRuleException("A new technician needs a password");
        }
        technicians.findByEmailIgnoreCase(request.email()).ifPresent(t -> {
            throw new ConflictException("Email " + request.email() + " is already used");
        });
        Technician technician = new Technician();
        apply(technician, request);
        return TechnicianResponse.from(technicians.save(technician));
    }

    @PutMapping("/{id}")
    @Transactional
    public TechnicianResponse update(@PathVariable Long id, @Valid @RequestBody TechnicianRequest request) {
        Technician technician = find(id);
        apply(technician, request);
        return TechnicianResponse.from(technician);
    }

    private Technician find(Long id) {
        return technicians.findById(id).orElseThrow(() -> new NotFoundException("Technician", id));
    }

    private void apply(Technician technician, TechnicianRequest request) {
        technician.setFullName(request.fullName().trim());
        technician.setEmail(request.email().trim().toLowerCase());
        technician.setSpecialization(request.specialization());
        technician.setRole(request.role());
        if (request.active() != null) {
            technician.setActive(request.active());
        }
        if (request.password() != null) {
            technician.setPasswordHash(passwordEncoder.encode(request.password()));
        }
    }
}
