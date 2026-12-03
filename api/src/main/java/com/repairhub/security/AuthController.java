package com.repairhub.security;

import com.repairhub.technician.Technician;
import com.repairhub.technician.TechnicianDtos.TechnicianResponse;
import com.repairhub.technician.TechnicianRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final TechnicianRepository technicians;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final SecurityProperties properties;
    private final CurrentTechnician currentTechnician;

    public AuthController(TechnicianRepository technicians, PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder,
                          SecurityProperties properties, CurrentTechnician currentTechnician) {
        this.technicians = technicians;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.properties = properties;
        this.currentTechnician = currentTechnician;
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    public record LoginResponse(String token, Instant expiresAt, TechnicianResponse technician) {
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        Technician technician = technicians.findByEmailIgnoreCase(request.email().trim())
                .filter(Technician::isActive)
                .filter(t -> passwordEncoder.matches(request.password(), t.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password"));

        Instant now = Instant.now();
        Instant expiresAt = now.plus(properties.tokenLifetime());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("repairhub")
                .subject(String.valueOf(technician.getId()))
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim("name", technician.getFullName())
                .claim("roles", List.of(technician.getRole().name()))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new LoginResponse(token, expiresAt, TechnicianResponse.from(technician));
    }

    @GetMapping("/me")
    public TechnicianResponse me() {
        return TechnicianResponse.from(currentTechnician.require());
    }
}
