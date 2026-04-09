package com.team21.uber.user.controller;

import com.team21.uber.user.dto.TopRiderDTO;
import com.team21.uber.user.model.Role;
import com.team21.uber.user.model.User;
import com.team21.uber.user.service.UserService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService service){
        userService = service;
    }
    @PutMapping("/{id}/deactivate")
    public User deactivateUser(@PathVariable Long id) {
        return userService.deactivateUser(id);
    }

//    @GetMapping("/reports/top-riders")
//    public ResponseEntity<List<TopRiderDTO>> getTopRiders(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
//            @RequestParam int limit
//    ) {
//        List<TopRiderDTO> result = userService.getTopRiders(startDate, endDate, limit);
//        return ResponseEntity.ok(result);
//    }
@GetMapping("/reports/top-riders")
public ResponseEntity<List<TopRiderDTO>> getTopRiders(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam int limit) {
    try {
        return ResponseEntity.ok(userService.getTopRiders(
                startDate.atStartOfDay(),           // converts to 2026-03-01T00:00:00
                endDate.atTime(23, 59, 59),         // converts to 2026-03-31T23:59:59
                limit));
    } catch (ResponseStatusException e) {
        throw e;
    } catch (RuntimeException e) {
        return ResponseEntity.badRequest().build();
    }
}

    @PostMapping
    public ResponseEntity<User> createUser(@RequestBody User user) {
        return ResponseEntity.ok(userService.createUser(user));
    }

    @GetMapping("/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(userService.getUserById(id));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @PutMapping("/{id}")
    public ResponseEntity<User> updateUser(@PathVariable Long id,
                                           @RequestBody User user) {
        try {
            return ResponseEntity.ok(userService.updateUser(id, user));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}