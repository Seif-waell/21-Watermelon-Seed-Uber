package com.team21.uber.user.controller;

import com.team21.uber.user.model.Role;
import com.team21.uber.user.model.User;
import com.team21.uber.user.service.UserService;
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

    @GetMapping(value = "/preferences/search", params = {"key", "value"})
    public List<User> filterUsersByPref(@RequestParam String key, @RequestParam String value){
        return userService.filterUsersByPref(key,value);
    }

    @PutMapping("/{userId}/addresses/{addressId}/default")
    public User setDefaultSavedAddress(@PathVariable Long userId, @PathVariable Long addressId){
        return userService.setDefaultSavedAddress(userId,addressId);
    }
}