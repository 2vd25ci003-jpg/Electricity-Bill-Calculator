package com.student.electricity.backend.authentication;

import com.student.electricity.backend.database.AppUserEntity;
import com.student.electricity.backend.repositories.BackendRepositories.UserRepo;
import com.student.electricity.backend.security.JwtTokenProvider;
import com.student.electricity.shared.models.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;

    public AuthController(UserRepo userRepo, PasswordEncoder passwordEncoder, JwtTokenProvider tokenProvider) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}

    public record RegisterRequest(
            @NotBlank String username,
            @NotBlank String password,
            @NotBlank String fullName,
            String email,
            String linkedConsumerId
    ) {}

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest req) {
        AppUserEntity user = userRepo.findByUsername(req.username().trim())
                .orElse(null);
        if (user == null || !user.isActive() || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid username or password."));
        }
        String token = tokenProvider.generateToken(user.getId(), user.getUsername(), user.getRole(), user.getLinkedConsumerId());
        return ResponseEntity.ok(Map.of(
                "token", token,
                "userId", user.getId(),
                "username", user.getUsername(),
                "fullName", user.getFullName(),
                "role", user.getRole().name(),
                "linkedConsumerId", user.getLinkedConsumerId() == null ? "" : user.getLinkedConsumerId()
        ));
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest req) {
        if (userRepo.findByUsername(req.username().trim()).isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Username already exists."));
        }
        AppUserEntity user = new AppUserEntity();
        user.setUsername(req.username().trim());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setFullName(req.fullName().trim());
        user.setEmail(req.email());
        user.setRole(Role.CUSTOMER);
        user.setLinkedConsumerId(req.linkedConsumerId());
        userRepo.save(user);
        return ResponseEntity.ok(Map.of("message", "Account registered successfully."));
    }
}
