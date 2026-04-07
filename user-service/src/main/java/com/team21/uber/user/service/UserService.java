package com.team21.uber.user.service;

import com.team21.uber.user.model.User;
import com.team21.uber.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpResponse;
import java.util.Map;
import java.util.Optional;

@Service
public class UserService {
    private final UserRepository userRepository;
    public UserService(UserRepository repo){
        userRepository=repo;
    }

    public User updateUserPrefs(Long id, Map<String, Object> newPrefs){
        User user = userRepository.findById(id)
                .orElseThrow(
                () -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "User not found"));

        Map<String, Object> preference = user.getPreferences();
        preference.putAll(newPrefs);
        user.setPreferences(preference);
        userRepository.save(user);
        return user;
    }
}


//for Testing
//public User addUser(User user) {
//    // Here you could add validation or preprocessing if needed
//    return userRepository.save(user);
//}
