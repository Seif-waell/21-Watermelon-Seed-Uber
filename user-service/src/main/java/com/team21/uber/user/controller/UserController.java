package com.team21.uber.user.controller;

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
    @GetMapping("/preferences/language")
    public ResponseEntity<List<User>> getUsersByLanguage(
            @RequestParam String lang,
            @RequestParam Integer minRides
    ) {
        return ResponseEntity.ok(userService.getUsersByLanguageAndMinRides(lang, minRides)
        );
    }
}