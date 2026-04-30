package com.team21.uber.user.service;

import com.team21.uber.user.auth.JwtService;
import com.team21.uber.user.auth.dto.AuthResponse;
import com.team21.uber.user.auth.dto.LoginRequest;
import com.team21.uber.user.auth.dto.RegisterRequest;
import com.team21.uber.user.model.AuthEvent;
import com.team21.uber.user.model.Role;
import com.team21.uber.user.model.User;
import com.team21.uber.user.model.UserStatus;
import com.team21.uber.user.repository.AuthEventRepository;
import com.team21.uber.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Map;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final AuthEventRepository authEventRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository,
                       AuthEventRepository authEventRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.authEventRepository = authEventRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterRequest request) {
        // a) Validate fields
        if (isBlank(request.getName()) || isBlank(request.getEmail())
                || isBlank(request.getPassword()) || isBlank(request.getPhone())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "All fields are required");
        }

        // b) Check uniqueness
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        if (userRepository.existsByPhone(request.getPhone())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Phone already registered");
        }

        // c) Hash password
        // d) Create user with RIDER role and ACTIVE status
        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone());
        user.setRole(Role.RIDER);
        user.setStatus(UserStatus.ACTIVE);
        user = userRepository.save(user);

        // e) Log REGISTERED event to MongoDB
        try {
            AuthEvent event = new AuthEvent(
                    user.getId(),
                    "REGISTERED",
                    LocalDateTime.now(),
                    Map.of("email", user.getEmail())
            );
            authEventRepository.save(event);
        } catch (Exception e) {
            // soft dependency — do not fail if MongoDB is down
        }

        // f) Generate token
        String token = jwtService.issueToken(user.getId(), user.getEmail(), user.getRole().name());

        // g) Return token and expiration
        return new AuthResponse(token, jwtService.getExpirationMs());
    }

    public AuthResponse login(LoginRequest request){
        User user= userRepository.findByEmail(request.email())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Wrong email or password"));
        if(!passwordEncoder.matches(request.password(),
                user.getPassword()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password");

        try {
            AuthEvent event = new AuthEvent(
                    user.getId(),
                    "LOGGED_IN",
                    LocalDateTime.now(),
                    Map.of("email", user.getEmail())
            );
            authEventRepository.save(event);
        } catch (Exception e) {
            // soft dependency — do not fail if MongoDB is down
        }

        String token = jwtService.issueToken(user.getId(),user.getEmail(), user.getRole().name());
        return new AuthResponse(token, jwtService.getExpirationMs());
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}