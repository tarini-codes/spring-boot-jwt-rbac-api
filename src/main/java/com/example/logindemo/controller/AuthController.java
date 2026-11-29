package com.example.logindemo.controller;

import com.example.logindemo.config.JwtUtil;
import com.example.logindemo.config.LoginAttemptService;
import com.example.logindemo.model.LoginRequest;
import com.example.logindemo.model.RegisterRequest;
import com.example.logindemo.model.Users;
import com.example.logindemo.repository.UserRepository;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final LoginAttemptService loginAttemptService;

    public AuthController(PasswordEncoder passwordEncoder,
                          UserRepository userRepository,
                          JwtUtil jwtUtil,
                          LoginAttemptService loginAttemptService) {
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
        this.loginAttemptService = loginAttemptService;
    }

    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "User registered successfully"),
            @ApiResponse(responseCode = "409", description = "Username already taken"),
            @ApiResponse(responseCode = "400", description = "Validation error")
    })
    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@Valid @RequestBody RegisterRequest request) {
        if (userRepository.findByUsername(request.getUsername()) != null) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Username already taken"));
        }

        Users user = new Users();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole("USER");

        userRepository.save(user);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", "User registered successfully!"));
    }

    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Login successful, JWT returned"),
            @ApiResponse(responseCode = "401", description = "Invalid username or password"),
            @ApiResponse(responseCode = "423", description = "Account temporarily locked")
    })
    @PostMapping("/login")
    public ResponseEntity<?> loginUser(@Valid @RequestBody LoginRequest loginData) {
        String username = loginData.getUsername();

        if (loginAttemptService.isBlocked(username)) {
            return ResponseEntity.status(HttpStatus.LOCKED)
                    .body(Map.of("error", "Account temporarily locked due to too many failed attempts. Try again in a few minutes."));
        }

        Users existingUser = userRepository.findByUsername(username);


        if (existingUser == null
                || !passwordEncoder.matches(loginData.getPassword(), existingUser.getPassword())) {
            loginAttemptService.loginFailed(username);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid username or password"));
        }

        loginAttemptService.loginSucceeded(username);
        String token = jwtUtil.generateToken(existingUser.getUsername(), existingUser.getRole());
        return ResponseEntity.ok(Map.of("token", token));
    }

    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Profile fetched successfully"),
            @ApiResponse(responseCode = "401", description = "Not authenticated")
    })
    @GetMapping("/profile")
    public ResponseEntity<?> getProfile(Authentication authentication) {
        return ResponseEntity.ok(Map.of("message",
                "Welcome to your protected profile, " + authentication.getName() + "!"));
    }

    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Admin dashboard accessed successfully"),
            @ApiResponse(responseCode = "403", description = "Insufficient role: ADMIN only")
    })
    @GetMapping("/admin/dashboard")
    public ResponseEntity<?> getAdminDashboard(Authentication authentication) {
        return ResponseEntity.ok(Map.of("message",
                "Welcome to the Admin Dashboard! " + authentication.getName() + "!"));
    }
}