package com.team21.uber.user.controller;

import com.team21.uber.user.dto.UserRideSummaryDTO;
import com.team21.uber.user.model.Role;
import com.team21.uber.user.model.User;
import com.team21.uber.user.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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

    @PostMapping
    public ResponseEntity<User> createUser(@RequestBody User user) {
        return ResponseEntity.ok(userService.createUser(user));
    }

//    @GetMapping("/{id}/ride-summary")
//    public ResponseEntity<UserRideSummaryDTO> getUserRideSummary(@PathVariable Long id) {
//        try {
//            return ResponseEntity.ok(userService.getUserRideSummary(id));
//        } catch (RuntimeException e) {
//            return ResponseEntity.notFound().build();
//        }
//    }
        @GetMapping("/{id}/ride-summary")
        public ResponseEntity<UserRideSummaryDTO> getUserRideSummary(@PathVariable Long id) {
            try {
                return ResponseEntity.ok(userService.getUserRideSummary(id));
            } catch (Exception e) {
                e.printStackTrace(); // 👈 ADD THIS
                return ResponseEntity.notFound().build();
            }
        }
}