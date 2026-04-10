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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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

    public List<User> filterUsersByPref(String key, Object value){
        if(key==null || value == null || key.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Key or value is blank");

        List<User> allUsers = userRepository.findAll();
        List<User> filtered= allUsers.stream().filter((user) -> {
            Map<String, Object> prefs = user.getPreferences();

            if (prefs == null || !prefs.containsKey(key)) {
                return false;
            }
            Object userValue = prefs.get(key);
            return userValue.toString().equals(value.toString());
        }).toList();

        return filtered;
    }
}