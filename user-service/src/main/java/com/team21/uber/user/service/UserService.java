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
import com.team21.uber.user.dto.UserRideSummaryDTO;

import java.util.List;
@Service
public class UserService {
    private final UserRepository userRepository;
    private final RideRepository rideRepository;

    public UserService(UserRepository repo, RideRepository rideRepository) {
        userRepository = repo;
        this.rideRepository = rideRepository;
    }
    public User createUser(User user) {
        return userRepository.save(user);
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

    public UserRideSummaryDTO getUserRideSummary(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        List<Object[]> results = userRepository.getRideSummaryByUserId(userId);

        if (results == null || results.isEmpty()) {
            return new UserRideSummaryDTO(user.getId(), user.getName(), 0, 0, 0, 0.0, 0.0);
        }

        Object[] result = results.get(0);

        return new UserRideSummaryDTO(
                ((Number) result[0]).longValue(),
                (String) result[1],
                ((Number) result[2]).intValue(),
                ((Number) result[3]).intValue(),
                ((Number) result[4]).intValue(),
                ((Number) result[5]).doubleValue(),
                ((Number) result[6]).doubleValue()
        );

    }
}