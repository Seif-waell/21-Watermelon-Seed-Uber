package com.team21.uber.user.service;

import com.team21.uber.ride.model.RideStatus;
import com.team21.uber.user.dto.TopRiderDTO;
import com.team21.uber.user.model.UserStatus;
import com.team21.uber.user.repository.UserRepository;
import com.team21.uber.ride.repository.RideRepository;
import com.team21.uber.user.model.User;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;


import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final RideRepository rideRepository;

    public UserService(UserRepository repo, RideRepository rideRepository) {
        userRepository = repo;
        this.rideRepository = rideRepository;
    }
    // ── CRUD ────────────────────────────────────────────────────────────────

    public User createUser(User user) {
        return userRepository.save(user);
    }

    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public User updateUser(Long id, User updated) {
        User user = getUserById(id);
        user.setName(updated.getName());
        user.setEmail(updated.getEmail());
        user.setPhone(updated.getPhone());
        user.setRole(updated.getRole());
        user.setStatus(updated.getStatus());
        user.setPreferences(updated.getPreferences());
        return userRepository.save(user);
    }

    public void deleteUser(Long id) {
        userRepository.deleteById(id);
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

    public List<TopRiderDTO> getTopRiders(LocalDateTime startDate, LocalDateTime endDate, int limit) {

        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "startDate must not be after endDate");
        }

        List<Object[]> results = userRepository.findTopRidersBySpending(startDate, endDate, limit);

        return results.stream().map(row -> new TopRiderDTO(
                ((Number) row[0]).longValue(),    // userId
                (String) row[1],                  // name
                ((Number) row[2]).doubleValue(),   // totalSpent
                ((Number) row[3]).longValue()      // rideCount
        )).collect(Collectors.toList());
    }
}