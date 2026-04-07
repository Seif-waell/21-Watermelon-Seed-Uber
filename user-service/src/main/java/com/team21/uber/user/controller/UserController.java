package com.team21.uber.user.controller;

import com.team21.uber.user.model.User;
import com.team21.uber.user.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService service){
        userService = service;
    }

    @PutMapping("/{id}/preferences")
    public User updateUserPrefs(
            @PathVariable Long id,
            @RequestBody Map<String, Object> newPrefs){

        return userService.updateUserPrefs(id, newPrefs);
    }
}

//    @PostMapping("/forTesting")
//    public ResponseEntity<User> addUser(@RequestBody User user) {
//        User savedUser = userService.addUser(user);
//        return ResponseEntity.ok(savedUser);
//    }
