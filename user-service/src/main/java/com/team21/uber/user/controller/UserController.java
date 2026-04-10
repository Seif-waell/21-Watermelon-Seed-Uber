package com.team21.uber.user.controller;
import com.team21.uber.user.model.Role;
import com.team21.uber.user.model.User;
import com.team21.uber.user.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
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

    @GetMapping(value = "/preferences/search", params = {"key", "value"})
    public List<User> filterUsersByPref(@RequestParam String key, @RequestParam String value){
        return userService.filterUsersByPref(key,value);
    }
    @PutMapping("/{id}/preferences")
    public User updateUserPrefs(
            @PathVariable Long id,
            @RequestBody Map<String, Object> newPrefs){
        return userService.updateUserPrefs(id, newPrefs);

    }

    @PutMapping("/{userId}/addresses/{addressId}/default")
    public User setDefaultSavedAddress(@PathVariable Long userId, @PathVariable Long addressId){
        return userService.setDefaultSavedAddress(userId,addressId);
    }
    @GetMapping("/preferences/language")
    public ResponseEntity<List<User>> getUsersByLanguage(
            @RequestParam String lang,
            @RequestParam Integer minRides
    ) {
        return ResponseEntity.ok(userService.getUsersByLanguageAndMinRides(lang, minRides)
        );
    }

    @GetMapping("/search")
    public List<User> searchUsers(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) Role role
    ) {
        return userService.searchUsers(name, email, role);
    }
}