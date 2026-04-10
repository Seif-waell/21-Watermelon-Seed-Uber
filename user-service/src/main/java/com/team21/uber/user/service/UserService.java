package com.team21.uber.user.service;

import com.team21.uber.ride.model.RideStatus;
import com.team21.uber.user.model.UserStatus;
import com.team21.uber.user.repository.UserRepository;
import com.team21.uber.ride.repository.RideRepository;
import com.team21.uber.user.model.User;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
@Service
public class UserService {
    private final UserRepository userRepository;
    private final RideRepository rideRepository;

    public UserService(UserRepository repo, RideRepository rideRepository) {
        userRepository = repo;
        this.rideRepository = rideRepository;
    }
    @Transactional
    public User deactivateUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"
                ));

        List<RideStatus> activeStatuses = List.of(
                RideStatus.REQUESTED,
                RideStatus.ACCEPTED,
                RideStatus.IN_PROGRESS
        );

        boolean hasActiveRides = rideRepository.existsByUserIdAndStatusIn(id, activeStatuses);

        if (hasActiveRides) {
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