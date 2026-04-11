package com.team21.uber.user.service;

import com.team21.uber.user.model.UserStatus;
import com.team21.uber.user.repository.UserRepository;
import com.team21.uber.user.model.User;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository repo) {
        this.userRepository = repo;
    }

    @Transactional
    public User deactivateUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"
                ));

        Long activeRideCount = userRepository.countActiveRidesByUserId(id);

        if (activeRideCount != null && activeRideCount > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "User has active rides"
            );
        }

        user.setStatus(UserStatus.DEACTIVATED);
        return userRepository.save(user);
    }

    public List<User> getUsersByLanguageAndMinRides(String lang, Integer minRides) {
        if (lang == null || lang.trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "lang must not be blank"
            );
        }

        if (minRides == null) {
            minRides = 0;
        }

        return userRepository.findUsersByLanguageAndMinCompletedRides(
                lang.trim(),
                minRides
        );
    }
}