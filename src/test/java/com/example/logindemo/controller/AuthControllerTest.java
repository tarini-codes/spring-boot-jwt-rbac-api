package com.example.logindemo.controller;

import com.example.logindemo.config.JwtUtil;
import com.example.logindemo.config.LoginAttemptService;
import com.example.logindemo.model.LoginRequest;
import com.example.logindemo.model.RegisterRequest;
import com.example.logindemo.model.Users;
import com.example.logindemo.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private LoginAttemptService loginAttemptService;

    @InjectMocks
    private AuthController authController;

    private RegisterRequest registerRequest(String username, String password) {
        RegisterRequest request = new RegisterRequest();
        request.setUsername(username);
        request.setPassword(password);
        return request;
    }

    private LoginRequest loginRequest(String username, String password) {
        LoginRequest request = new LoginRequest();
        request.setUsername(username);
        request.setPassword(password);
        return request;
    }

    @Test
    void register_newUser_returns201_andAlwaysAssignsUserRole() {
        when(userRepository.findByUsername("tarini_01")).thenReturn(null);
        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");

        ResponseEntity<?> response =
                authController.registerUser(registerRequest("tarini_01", "password123"));

        assertThat(response.getStatusCode().value()).isEqualTo(201);

        ArgumentCaptor<Users> savedUser = ArgumentCaptor.forClass(Users.class);
        verify(userRepository).save(savedUser.capture());
        assertThat(savedUser.getValue().getRole()).isEqualTo("USER");
        assertThat(savedUser.getValue().getPassword()).isEqualTo("hashed-password");
    }

    @Test
    void register_existingUsername_returns409_andDoesNotSave() {
        when(userRepository.findByUsername("tarini_01")).thenReturn(new Users());

        ResponseEntity<?> response =
                authController.registerUser(registerRequest("tarini_01", "password123"));

        assertThat(response.getStatusCode().value()).isEqualTo(409);
        verify(userRepository, never()).save(any(Users.class));
    }

    @Test
    void login_validCredentials_returns200_withToken() {
        Users user = new Users();
        user.setUsername("tarini_01");
        user.setPassword("hashed-password");
        user.setRole("USER");

        when(loginAttemptService.isBlocked("tarini_01")).thenReturn(false);
        when(userRepository.findByUsername("tarini_01")).thenReturn(user);
        when(passwordEncoder.matches("password123", "hashed-password")).thenReturn(true);
        when(jwtUtil.generateToken("tarini_01", "USER")).thenReturn("fake-jwt-token");

        ResponseEntity<?> response =
                authController.loginUser(loginRequest("tarini_01", "password123"));

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isEqualTo(Map.of("token", "fake-jwt-token"));
        verify(loginAttemptService).loginSucceeded("tarini_01");
    }

    @Test
    void login_wrongPassword_returns401_andRecordsFailedAttempt() {
        Users user = new Users();
        user.setUsername("tarini_01");
        user.setPassword("hashed-password");
        user.setRole("USER");

        when(loginAttemptService.isBlocked("tarini_01")).thenReturn(false);
        when(userRepository.findByUsername("tarini_01")).thenReturn(user);
        when(passwordEncoder.matches("wrong-password", "hashed-password")).thenReturn(false);

        ResponseEntity<?> response =
                authController.loginUser(loginRequest("tarini_01", "wrong-password"));

        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getBody()).isEqualTo(Map.of("error", "Invalid username or password"));
        verify(loginAttemptService).loginFailed("tarini_01");
    }

    @Test
    void login_lockedAccount_returns423_andNeverChecksDatabase() {
        when(loginAttemptService.isBlocked("tarini_01")).thenReturn(true);

        ResponseEntity<?> response =
                authController.loginUser(loginRequest("tarini_01", "password123"));

        assertThat(response.getStatusCode().value()).isEqualTo(423);
        verify(userRepository, never()).findByUsername(any());
    }
}